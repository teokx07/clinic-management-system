document.addEventListener('DOMContentLoaded', () => {

    // ==================================================
    // Shared State
    // ==================================================

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    const doctorModal = document.getElementById('noShowModal');
    const receptionistModal = document.getElementById('appointmentActionModal');
    const patientCancelModal = document.getElementById('patientCancelModal');
    const patientRescheduleModal = document.getElementById('patientRescheduleModal');

    let selectedAction = null;
    let selectedAppointmentId = null;
    let selectedEndpoint = null;
    let isSubmitting = false;

    // ==================================================
    // Shared Helpers
    // ==================================================

    function getHeaders(contentType) {
        if (!csrfToken || !csrfHeader) {
            throw new Error(
                'Security token is unavailable. Please refresh the page and try again.'
            );
        }

        return {
            'Content-Type': contentType,
            [csrfHeader]: csrfToken
        };
    }

    function showError(element, message) {
        if (!element) return;

        element.textContent = message;
        element.style.display = 'block';
    }

    async function getResponseError(response) {
        try {
            const result = await response.json();

            return result.message
                || result.error
                || 'The request could not be completed.';
        } catch {
            return 'The request could not be completed. Please try again.';
        }
    }

    async function submitAction(endpoint, action, reason) {
        const isCancellation = action === 'cancel';

        const options = {
            method: 'POST',
            headers: getHeaders(
                isCancellation
                    ? 'application/json'
                    : 'application/x-www-form-urlencoded'
            ),
            body: isCancellation
                ? JSON.stringify({reason})
                : new URLSearchParams({reason}).toString()
        };

        const response = await fetch(endpoint, options);

        if (!response.ok) {
            throw new Error(await getResponseError(response));
        }

        window.location.reload();
    }

    // ==================================================
    // Doctor No-Show
    // ==================================================

    if (doctorModal) {
        const reasonInput = document.getElementById('noShowReason');
        const errorElement = document.getElementById('noShowError');
        const confirmButton = document.getElementById('confirmNoShowBtn');

        window.openNoShowModal = (button) => {
            selectedAppointmentId = button.dataset.appointmentId;
            selectedEndpoint = button.dataset.endpoint;

            if (!selectedAppointmentId || !selectedEndpoint) {
                return;
            }

            reasonInput.value = '';
            errorElement.textContent = '';
            errorElement.style.display = 'none';

            doctorModal.style.display = 'flex';
            document.body.style.overflow = 'hidden';

            confirmButton.disabled = false;
            confirmButton.textContent = 'Confirm No-Show';

            reasonInput.focus();
        };

        window.closeNoShowModal = () => {
            if (isSubmitting) return;

            doctorModal.style.display = 'none';
            document.body.style.overflow = '';

            selectedAppointmentId = null;
            selectedEndpoint = null;

            reasonInput.value = '';
        };

        window.confirmNoShow = async () => {
            if (isSubmitting) return;

            const reason = reasonInput.value.trim();

            if (!reason) {
                showError(errorElement, 'Please provide a reason.');
                reasonInput.focus();
                return;
            }

            if (!selectedEndpoint) {
                showError(errorElement, 'No appointment has been selected.');
                return;
            }

            isSubmitting = true;
            confirmButton.disabled = true;
            confirmButton.textContent = 'Processing...';

            try {
                await submitAction(
                    selectedEndpoint,
                    'no-show',
                    reason
                );
            } catch (error) {
                showError(errorElement, error.message);

                confirmButton.disabled = false;
                confirmButton.textContent = 'Confirm No-Show';
            } finally {
                isSubmitting = false;
            }
        };

        doctorModal.addEventListener('click', (event) => {
            if (event.target === doctorModal) {
                window.closeNoShowModal();
            }
        });
    }

    // ==================================================
    // Receptionist Shared Appointment Action Modal
    // ==================================================

    if (receptionistModal) {
        const title = document.getElementById('appointmentActionTitle');
        const description = document.getElementById('appointmentActionDescription');
        const reasonInput = document.getElementById('appointmentActionReason');
        const errorElement = document.getElementById('appointmentActionError');
        const confirmButton = document.getElementById('confirmAppointmentAction');

        function openReceptionistActionModal(button, action) {
            selectedAppointmentId = button.dataset.appointmentId;
            selectedEndpoint = button.dataset.endpoint;
            selectedAction = action;

            if (!selectedAppointmentId || !selectedEndpoint) {
                return;
            }

            const isCancellation = action === 'cancel';

            title.textContent = isCancellation
                ? 'Cancel Appointment'
                : 'Mark Appointment as No-Show';

            description.textContent = isCancellation
                ? 'Please provide a reason for cancelling this appointment.'
                : 'Please provide a reason for marking this appointment as No-Show.';

            confirmButton.textContent = isCancellation
                ? 'Confirm Cancellation'
                : 'Confirm No-Show';

            confirmButton.classList.toggle('btn-danger', isCancellation);
            confirmButton.classList.toggle('btn-primary', !isCancellation);

            reasonInput.value = '';

            errorElement.textContent = '';
            errorElement.style.display = 'none';

            receptionistModal.style.display = 'flex';
            document.body.style.overflow = 'hidden';

            confirmButton.disabled = false;
            reasonInput.focus();
        }

        window.openNoShowModal = (button) => {
            openReceptionistActionModal(button, 'no-show');
        };

        window.openCancelModal = (button) => {
            openReceptionistActionModal(button, 'cancel');
        };

        window.closeAppointmentActionModal = () => {
            if (isSubmitting) return;

            receptionistModal.style.display = 'none';
            document.body.style.overflow = '';

            selectedAppointmentId = null;
            selectedEndpoint = null;
            selectedAction = null;

            reasonInput.value = '';
        };

        window.confirmAppointmentAction = async () => {
            if (isSubmitting) return;

            const reason = reasonInput.value.trim();

            if (!reason) {
                showError(errorElement, 'Please provide a reason.');
                reasonInput.focus();
                return;
            }

            if (!selectedEndpoint || !selectedAction) {
                showError(
                    errorElement,
                    'No appointment action has been selected.'
                );
                return;
            }

            isSubmitting = true;
            confirmButton.disabled = true;
            confirmButton.textContent = 'Processing...';

            try {
                await submitAction(
                    selectedEndpoint,
                    selectedAction,
                    reason
                );
            } catch (error) {
                showError(errorElement, error.message);

                confirmButton.disabled = false;
                confirmButton.textContent = selectedAction === 'cancel'
                    ? 'Confirm Cancellation'
                    : 'Confirm No-Show';
            } finally {
                isSubmitting = false;
            }
        };

        receptionistModal.addEventListener('click', (event) => {
            if (event.target === receptionistModal) {
                window.closeAppointmentActionModal();
            }
        });
    }

    // ==================================================
    // Patient Appointment Modals
    // ==================================================

    const patientCancelForm = document.getElementById('patientCancelForm');
    const patientRescheduleForm = document.getElementById('patientRescheduleForm');

    // Add CSRF fields because these forms submit normal POST requests.
    function addCsrfField(form) {
        if (!form || !csrfToken || !csrfHeader) return;

        const csrfParameter = document.querySelector(
            'meta[name="_csrf_parameter"]'
        )?.content || '_csrf';

        let csrfInput = form.querySelector('input[name="' + csrfParameter + '"]');

        if (!csrfInput) {
            csrfInput = document.createElement('input');
            csrfInput.type = 'hidden';
            csrfInput.name = csrfParameter;
            form.appendChild(csrfInput);
        }

        csrfInput.value = csrfToken;
    }

    addCsrfField(patientCancelForm);
    addCsrfField(patientRescheduleForm);

    // Patient cancellation modal
    if (patientCancelModal && patientCancelForm) {
        const reasonInput = document.getElementById('patientCancelReason');

        window.openPatientCancelModal = (button) => {
            const endpoint = button.dataset.endpoint;

            if (!endpoint) return;

            patientCancelForm.action = endpoint;
            patientCancelForm.reset();

            addCsrfField(patientCancelForm);

            patientCancelModal.style.display = 'flex';
            document.body.style.overflow = 'hidden';

            reasonInput.focus();
        };

        window.closePatientCancelModal = () => {
            patientCancelModal.style.display = 'none';
            document.body.style.overflow = '';
            patientCancelForm.reset();
        };

        patientCancelModal.addEventListener('click', (event) => {
            if (event.target === patientCancelModal) {
                window.closePatientCancelModal();
            }
        });
    }

    // Patient reschedule modal
    if (patientRescheduleModal && patientRescheduleForm) {
        const dateInput = document.getElementById('patientRescheduleDate');

        window.openPatientRescheduleModal = (button) => {
            const endpoint = button.dataset.endpoint;

            if (!endpoint) return;

            patientRescheduleForm.action = endpoint;
            patientRescheduleForm.reset();

            addCsrfField(patientRescheduleForm);

            // Do not allow selecting a date before today.
            const today = new Date();
            const localToday = new Date(
                today.getTime() - today.getTimezoneOffset() * 60000
            ).toISOString().split('T')[0];

            dateInput.min = localToday;

            patientRescheduleModal.style.display = 'flex';
            document.body.style.overflow = 'hidden';

            dateInput.focus();
        };

        window.closePatientRescheduleModal = () => {
            patientRescheduleModal.style.display = 'none';
            document.body.style.overflow = '';
            patientRescheduleForm.reset();
        };

        patientRescheduleModal.addEventListener('click', (event) => {
            if (event.target === patientRescheduleModal) {
                window.closePatientRescheduleModal();
            }
        });
    }

    // ==================================================
    // Close Modals with Escape
    // ==================================================

    document.addEventListener('keydown', (event) => {
        if (event.key !== 'Escape' || isSubmitting) {
            return;
        }

        if (doctorModal?.style.display === 'flex') {
            window.closeNoShowModal();
        }

        if (receptionistModal?.style.display === 'flex') {
            window.closeAppointmentActionModal();
        }

        if (patientCancelModal?.style.display === 'flex') {
            window.closePatientCancelModal();
        }

        if (patientRescheduleModal?.style.display === 'flex') {
            window.closePatientRescheduleModal();
        }
    });

});
