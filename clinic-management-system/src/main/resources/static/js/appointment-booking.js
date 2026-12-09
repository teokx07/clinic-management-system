document.addEventListener("DOMContentLoaded", () => {
    const bookingPage = document.getElementById("bookingPage");

    if (!bookingPage) {
        return;
    }

    const branchId = bookingPage.dataset.branchId;
    const searchUrl = bookingPage.dataset.searchUrl;
    const availabilityUrl = bookingPage.dataset.availabilityUrl;
    const bookingUrl = bookingPage.dataset.bookingUrl;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    let selectedPatientEmail = null;

    const patientNameInput = document.getElementById("patientName");
    const patientResults = document.getElementById("patientResults");
    const patientSearchMessage = document.getElementById("patientSearchMessage");

    const selectedPatientSection =
        document.getElementById("selectedPatientSection");
    const selectedPatientDetails =
        document.getElementById("selectedPatientDetails");

    const doctorSelect = document.getElementById("doctor");
    const appointmentDateInput = document.getElementById("appointmentDate");
    const visitTypeSelect = document.getElementById("visitType");
    const startTimeSelect = document.getElementById("startTime");
    const appointmentTypeSelect = document.getElementById("appointmentType");

    const availabilityMessage =
        document.getElementById("availabilityMessage");
    const bookingMessage =
        document.getElementById("bookingMessage");

    const searchPatientButton =
        document.getElementById("searchPatientButton");
    const findTimesButton =
        document.getElementById("findTimesButton");
    const bookAppointmentButton =
        document.getElementById("bookAppointmentButton");

    async function readResponse(response) {
        const responseText = await response.text();

        if (!response.ok) {
            try {
                const errorData = JSON.parse(responseText);
                throw new Error(
                    errorData.message || errorData.detail || "Request failed."
                );
            } catch (error) {
                if (error instanceof SyntaxError) {
                    throw new Error(responseText || "Request failed.");
                }
                throw error;
            }
        }

        if (!responseText) {
            return null;
        }

        return JSON.parse(responseText);
    }

    function clearAvailableTimes(message) {
        startTimeSelect.innerHTML = "";
        startTimeSelect.add(new Option(
            message || "Find available times first",
            ""
        ));
        startTimeSelect.disabled = true;
    }

    function setMessage(element, message, type = "") {
        element.textContent = message;
        element.className = "booking-message";

        if (type) {
            element.classList.add(type);
        }
    }

    function clearPatientSelection() {
        selectedPatientEmail = null;
        selectedPatientSection.hidden = true;
        selectedPatientDetails.textContent = "";
        clearAvailableTimes();
    }

    function renderPatientResult(patient) {
        const result = document.createElement("div");
        result.className = "patient-result";

        const info = document.createElement("div");
        info.className = "patient-result-info";

        const name = document.createElement("div");
        name.className = "patient-result-name";
        name.textContent = patient.fullName;

        const meta = document.createElement("div");
        meta.className = "patient-result-meta";
        meta.textContent =
            (patient.email || "No email") +
            " · " +
            (patient.phone || "No phone");

        info.append(name, meta);

        const selectButton = document.createElement("button");
        selectButton.type = "button";
        selectButton.className = "btn btn-outline btn-sm";
        selectButton.textContent = "Select Patient";

        selectButton.addEventListener("click", () => {
            if (!patient.email) {
                setMessage(
                    patientSearchMessage,
                    "This patient does not have an email address and cannot be selected."
                );
                return;
            }

            selectedPatientEmail = patient.email;

            selectedPatientDetails.textContent =
                patient.fullName +
                " · " + patient.email +
                " · " + (patient.phone || "No phone");

            selectedPatientSection.hidden = false;
            patientResults.innerHTML = "";

            setMessage(patientSearchMessage, "Patient selected.");
            clearAvailableTimes();
        });

        result.append(info, selectButton);
        patientResults.appendChild(result);
    }

    searchPatientButton.addEventListener("click", async () => {
        const name = patientNameInput.value.trim();

        patientResults.innerHTML = "";
        clearPatientSelection();
        setMessage(patientSearchMessage, "");
        setMessage(bookingMessage, "");

        if (!name) {
            setMessage(patientSearchMessage, "Please enter a patient name.");
            return;
        }

        searchPatientButton.disabled = true;
        searchPatientButton.textContent = "Searching...";
        setMessage(patientSearchMessage, "Searching for patients...");

        try {
            const response = await fetch(
                searchUrl + "?name=" + encodeURIComponent(name),
                {
                    method: "GET",
                    credentials: "same-origin"
                }
            );

            const patients = await readResponse(response);

            if (!patients || patients.length === 0) {
                setMessage(patientSearchMessage, "No matching patients found.");
                return;
            }

            patients.forEach(renderPatientResult);

            setMessage(
                patientSearchMessage,
                patients.length + " matching patient(s) found. Select one to continue."
            );

        } catch (error) {
            setMessage(patientSearchMessage, error.message);
        } finally {
            searchPatientButton.disabled = false;
            searchPatientButton.textContent = "Search Patient";
        }
    });

    patientNameInput.addEventListener("keydown", event => {
        if (event.key === "Enter") {
            event.preventDefault();
            searchPatientButton.click();
        }
    });

    document.getElementById("changePatientButton")
        .addEventListener("click", () => {
            clearPatientSelection();
            setMessage(patientSearchMessage, "Search and select a patient.");
            patientNameInput.focus();
        });

    findTimesButton.addEventListener("click", async () => {
        setMessage(availabilityMessage, "");
        clearAvailableTimes();

        const doctorId = doctorSelect.value;
        const appointmentDate = appointmentDateInput.value;
        const visitType = visitTypeSelect.value;

        if (!doctorId || !appointmentDate || !visitType) {
            setMessage(
                availabilityMessage,
                "Please select a doctor, appointment date and visit duration."
            );
            return;
        }

        const params = new URLSearchParams({
            branchId: branchId,
            doctorId: doctorId,
            appointmentDate: appointmentDate,
            visitType: visitType
        });

        findTimesButton.disabled = true;
        findTimesButton.textContent = "Checking...";

        setMessage(availabilityMessage, "Checking available times...");

        try {
            const response = await fetch(
                availabilityUrl + "?" + params.toString(),
                {
                    method: "GET",
                    credentials: "same-origin"
                }
            );

            const availableTimes = await readResponse(response);

            clearAvailableTimes("Select an available time");

            if (!availableTimes || availableTimes.length === 0) {
                setMessage(
                    availabilityMessage,
                    "No available times for the selected date."
                );
                return;
            }

            availableTimes.forEach(time => {
                startTimeSelect.add(new Option(time, time));
            });

            startTimeSelect.disabled = false;

            setMessage(
                availabilityMessage,
                "Available times loaded. Please select a time."
            );

        } catch (error) {
            setMessage(availabilityMessage, error.message);
        } finally {
            findTimesButton.disabled = false;
            findTimesButton.textContent = "Find Available Times";
        }
    });

    function resetAvailability() {
        clearAvailableTimes();
        setMessage(availabilityMessage, "");
    }

    doctorSelect.addEventListener("change", resetAvailability);
    appointmentDateInput.addEventListener("change", resetAvailability);
    visitTypeSelect.addEventListener("change", resetAvailability);

    bookAppointmentButton.addEventListener("click", async () => {
        setMessage(bookingMessage, "");

        if (!selectedPatientEmail) {
            setMessage(
                bookingMessage,
                "Please search for and select a patient first."
            );
            return;
        }

        const doctorId = doctorSelect.value;
        const appointmentDate = appointmentDateInput.value;
        const startTime = startTimeSelect.value;
        const visitType = visitTypeSelect.value;
        const appointmentType = appointmentTypeSelect.value;
        const reason = document.getElementById("reason").value.trim();

        if (!doctorId || !appointmentDate || !startTime ||
            !visitType || !appointmentType || !reason) {
            setMessage(
                bookingMessage,
                "Please complete all required appointment details."
            );
            return;
        }

        const params = new URLSearchParams({
            patientEmail: selectedPatientEmail
        });

        const requestBody = {
            doctorId: Number(doctorId),
            appointmentDate: appointmentDate,
            startTime: startTime,
            visitType: visitType,
            appointmentType: appointmentType,
            reason: reason
        };

        bookAppointmentButton.disabled = true;
        bookAppointmentButton.textContent = "Booking...";

        setMessage(bookingMessage, "Booking appointment...");

        try {
            const response = await fetch(
                bookingUrl + "?" + params.toString(),
                {
                    method: "POST",
                    credentials: "same-origin",
                    headers: {
                        "Content-Type": "application/json",
                        [csrfHeader]: csrfToken
                    },
                    body: JSON.stringify(requestBody)
                }
            );

            await readResponse(response);

            setMessage(
                bookingMessage,
                "Appointment booked successfully."
            );

            selectedPatientEmail = null;
            selectedPatientSection.hidden = true;
            selectedPatientDetails.textContent = "";
            patientNameInput.value = "";
            patientResults.innerHTML = "";

            doctorSelect.value = "";
            appointmentDateInput.value = "";
            visitTypeSelect.value = "";
            appointmentTypeSelect.value = "";
            document.getElementById("reason").value = "";

            clearAvailableTimes();
            setMessage(patientSearchMessage, "");
            setMessage(availabilityMessage, "");

        } catch (error) {
            setMessage(bookingMessage, error.message);
        } finally {
            bookAppointmentButton.disabled = false;
            bookAppointmentButton.innerHTML =
                'Book Appointment <span aria-hidden="true">&rarr;</span>';
        }
    });
});
