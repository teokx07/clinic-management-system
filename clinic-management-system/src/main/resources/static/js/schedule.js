document.addEventListener("DOMContentLoaded", function () {

    // =====================================
    // OPEN MODAL
    // =====================================

    document.querySelectorAll("[data-modal-open]").forEach(button => {

        button.addEventListener("click", function () {

            const modalId = this.dataset.modalOpen;
            const modal = document.getElementById(modalId);

            if (!modal) {
                return;
            }

            modal.classList.add("is-open");
            modal.setAttribute("aria-hidden", "false");

            document.body.classList.add("schedule-modal-open");

            const firstInput = modal.querySelector(
                "input:not([type='hidden']), select"
            );

            if (firstInput) {
                firstInput.focus();
            }
        });

    });


    // =====================================
    // CLOSE MODAL
    // =====================================

    function closeModal(modal) {

        if (!modal) {
            return;
        }

        modal.classList.remove("is-open");
        modal.setAttribute("aria-hidden", "true");

        const anotherModalOpen = document.querySelector(
            ".schedule-modal.is-open"
        );

        if (!anotherModalOpen) {
            document.body.classList.remove("schedule-modal-open");
        }

    }


    // Close buttons
    document.querySelectorAll("[data-modal-close]").forEach(button => {

        button.addEventListener("click", function () {

            const modal = this.closest(".schedule-modal");

            closeModal(modal);

        });

    });


    // =====================================
    // CLOSE WHEN CLICKING BACKDROP
    // =====================================

    document.querySelectorAll(".schedule-modal").forEach(modal => {

        modal.addEventListener("click", function (event) {

            if (event.target === modal) {
                closeModal(modal);
            }

        });

    });


    // =====================================
    // CLOSE WITH ESCAPE KEY
    // =====================================

    document.addEventListener("keydown", function (event) {

        if (event.key === "Escape") {

            const openModals = document.querySelectorAll(
                ".schedule-modal.is-open"
            );

            openModals.forEach(closeModal);

        }

    });


    // =====================================
    // CONFIRM DEACTIVATE / REACTIVATE
    // =====================================

    document.querySelectorAll("form[data-confirm]").forEach(form => {

        form.addEventListener("submit", function (event) {

            const message = this.dataset.confirm;

            const confirmed = window.confirm(message);

            if (!confirmed) {
                event.preventDefault();
            }

        });

    });

});
