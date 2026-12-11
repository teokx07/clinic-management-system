(() => {
    const $ = (id) => document.getElementById(id);
    const appointment = $("appointmentId");
    if (!appointment) return;
    const status = $("recordMessage");
    let medicalRecordId = null;
    const csrf = () => {
        const token = document.querySelector('meta[name="_csrf"]')?.content;
        const header = document.querySelector('meta[name="_csrf_header"]')?.content;
        return token && header ? {[header]: token} : {};
    };

    async function api(url, options = {}) {
        const method = (options.method || "GET").toUpperCase();
        const headers = {...(options.headers || {})};
        if (method !== "GET") Object.assign(headers, csrf());
        const response = await fetch(url, {...options, headers});
        if (!response.ok) {
            const errorBody = await response.json().catch(() => null);
            const message = errorBody?.message || `Request failed (${response.status})`;
            throw new Error(message);
        }
        return response.status === 204 ? null : response.json();
    }

    function notify(message, kind = "") {
        status.textContent = message;
        status.className = `clinical-status ${kind}`;
    }

    async function loadTests() {
        const host = $("testTypes");
        host.textContent = "Loading test catalogue…";
        try {
            const types = await api("/api/clinical-tests/types");
            host.replaceChildren();
            types.forEach(type => {
                const label = document.createElement("label");
                label.className = "test-choice";
                const input = document.createElement("input");
                input.type = "checkbox";
                input.value = type.clinicalTestTypeId;
                const text = document.createElement("span");
                text.textContent = type.testName;
                label.append(input, text);
                host.append(label);
            });
            if (!types.length) host.textContent = "No clinical tests are currently available.";
        } catch (e) {
            host.textContent = e.message;
        }
    }

    async function loadOrderedTests() {
        if (!appointment.value) return;
        const host = $("orderedTests");
        try {
            const tests = await api(`/api/clinical-tests/appointments/${appointment.value}`);
            const allTestsReviewed = tests.every(
                test => test.testStatus === "REVIEWED"
            );
            $("finalizeRecord").disabled = !medicalRecordId || !allTestsReviewed;
            host.replaceChildren();
            if (!tests.length) {
                host.textContent = "No tests have been requested for this appointment.";
                return;
            }
            tests.forEach(test => {
                const row = document.createElement("div");
                row.className = "test-row";
                const label = document.createElement("span");
                label.textContent = `${test.testName} · ${test.testStatus} · ${test.resultValue || "Awaiting result"}`;
                row.append(label);
                if (test.testStatus === "RECORDED") {
                    const btn = document.createElement("button");
                    btn.type = "button";
                    btn.className = "btn btn-outline btn-sm";
                    btn.textContent = "Review result";
                    btn.addEventListener("click", async () => {
                        try {
                            await api(`/api/clinical-tests/${test.orderedTestId}/review`, {method: "POST"});
                            notify("Test result reviewed.", "success");
                            await loadOrderedTests();
                        } catch (e) {
                            notify(e.message, "error");
                        }
                    });
                    row.append(btn);
                }
                host.append(row);
            });
        } catch (e) {
            notify(e.message, "error");
        }
    }

    appointment.addEventListener("change", async () => {
        const selectedOption = appointment.selectedOptions[0];
        const patientName = selectedOption?.dataset.patientName;

        $("consultationNotesHeading").textContent = patientName
            ? `Medical Records for ${patientName}`
            : "Medical Records";

        medicalRecordId = null;
        $("medicalRecordId").textContent = "Not created";
        $("recordForm").reset();

        $("orderedTests").textContent = "Loading test requests…";

        if (!appointment.value) {
            $("orderedTests").textContent = "Choose an appointment to load tests.";
            return;
        }

        try {
            const records = await api(
                `/api/doctor/medical-records/appointments/${appointment.value}/versions`
            );

            const currentRecord = records.find(record => record.current);

            if (currentRecord) {
                medicalRecordId = currentRecord.medicalRecordId;

                $("recordForm").elements.namedItem("symptoms").value =
                    currentRecord.symptoms || "";

                $("recordForm").elements.namedItem("diagnosis").value =
                    currentRecord.diagnosis || "";

                $("recordForm").elements.namedItem("treatmentPlan").value =
                    currentRecord.treatmentPlan || "";

                $("recordForm").elements.namedItem("doctorNotes").value =
                    currentRecord.doctorNotes || "";

                $("medicalRecordId").textContent = `#${medicalRecordId}`;

                const isAwaitingResults =
                    currentRecord.recordStatus === "AWAITING_TEST_RESULTS";

                const saveButton =
                    $("recordForm").querySelector('button[type="submit"]');

                saveButton.disabled = false;
                $("finalizeRecord").disabled = isAwaitingResults;

                if (isAwaitingResults) {
                    notify(
                        "Your draft is saved. Waiting for the receptionist to record all clinical test results.",
                        "success"
                    );
                } else {
                    notify("Existing draft loaded. You can continue editing it.", "success");
                }
            }

        } catch (e) {
            notify(`Could not load the existing medical record: ${e.message}`, "error");
        }

        await loadOrderedTests();
    });

    $("recordForm").addEventListener("submit", async event => {
        event.preventDefault();
        if (!appointment.value) return notify("Choose an appointment first.", "error");
        const payload = Object.fromEntries(new FormData(event.currentTarget).entries());
        payload.appointmentId = Number(appointment.value);
        try {
            const url = medicalRecordId ? `/api/doctor/medical-records/${medicalRecordId}/draft` : "/api/doctor/medical-records";
            const record = await api(url, {
                method: medicalRecordId ? "PUT" : "POST",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify(payload)
            });
            medicalRecordId = record.medicalRecordId;
            $("medicalRecordId").textContent = `#${medicalRecordId}`;
            notify("Draft medical record saved.", "success");
        } catch (e) {
            notify(e.message, "error");
        }
    });
    $("orderTests").addEventListener("click", async () => {
        if (!medicalRecordId || !appointment.value) return notify("Save the medical record before requesting tests.", "error");
        const ids = [...$("testTypes").querySelectorAll("input:checked")].map(el => Number(el.value));
        if (!ids.length) return notify("Select at least one test.", "error");
        try {
            await api(`/api/clinical-tests/appointments/${appointment.value}`, {
                method: "POST",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify({clinicalTestTypeIds: ids})
            });
            notify("Test requests saved.", "success");
            await loadOrderedTests();
        } catch (e) {
            notify(e.message, "error");
        }
    });
    $("finalizeRecord").addEventListener("click", async () => {
        if (!medicalRecordId) return notify("Save a medical record first.", "error");
        if (!window.confirm("Finalize this medical record? Review it carefully before continuing.")) return;
        try {
            await api(`/api/doctor/medical-records/${medicalRecordId}/finalize`, {method: "POST"});
            notify("Medical record finalized. You can now create a prescription from the Prescriptions page.", "success");
        } catch (e) {
            notify(e.message, "error");
        }
    });
    loadTests();

    document.querySelectorAll(".workflow-disclosure").forEach(disclosure => {

        disclosure.addEventListener("mouseenter", () => {
            disclosure.open = true;
        });

        disclosure.addEventListener("mouseleave", () => {
            if (!disclosure.contains(document.activeElement)) {
                disclosure.open = false;
            }
        });

    });
})();
