(() => {
    const $ = id => document.getElementById(id);
    const appointment = $("appointmentId");
    if (!appointment) return;
    const status = $("prescriptionMessage");
    const csrf = () => {
        const token = document.querySelector('meta[name="_csrf"]')?.content;
        const header = document.querySelector('meta[name="_csrf_header"]')?.content;
        return token && header ? {[header]: token} : {};
    };

    async function api(url, options = {}) {
        const method = (options.method || "GET").toUpperCase(), headers = {...(options.headers || {})};
        if (method !== "GET") Object.assign(headers, csrf());
        const response = await fetch(url, {...options, headers});
        if (!response.ok) {
            const errorBody = await response.json().catch(() => null);
            const message = errorBody?.message || `Request failed (${response.status})`;
            throw new Error(message);
        }
        return response.status === 204 ? null : response.json();
    }

    function notify(msg, kind = "") {
        status.textContent = msg;
        status.className = `clinical-status ${kind}`;
    }

    let medications = [];

    async function loadMedications() {
        try {
            medications = await api("/api/doctor/medications");
        } catch (e) {
            notify(`Unable to load medicine catalogue: ${e.message}`, "error");
        }
    }

    async function loadFinalizedRecords() {
        const host = $("recordChoices");

        if (!appointment.value) {
            host.replaceChildren();
            return;
        }

        host.textContent = "Loading medical records…";
        try {
            const records = await api(`/api/doctor/medical-records/appointments/${appointment.value}/versions`);
            host.replaceChildren();
            const eligible = records.filter(r => r.recordStatus === "FINALIZED");
            if (!eligible.length) {
                host.textContent = "No finalized medical record was found for this appointment. Complete and finalize the record first.";
                return;
            }
            eligible.forEach(r => {
                const label = document.createElement("label");
                label.className = "rx-record-option";
                const radio = document.createElement("input");
                radio.type = "radio";
                radio.name = "medicalRecordId";
                radio.value = r.medicalRecordId;
                radio.required = true;
                const body = document.createElement("span");
                const title = document.createElement("strong");
                title.textContent = `Record #${r.medicalRecordId} · Version ${r.versionNumber}`;
                const detail = document.createElement("span");
                detail.textContent = `${r.createdAt || "Date unavailable"} · ${r.diagnosis || "No diagnosis summary"}`;
                body.append(title, detail);
                label.append(radio, body);
                host.append(label);
            });
        } catch (e) {
            host.textContent = e.message;
        }
    }

    function addItem() {
        const row = document.createElement("div");
        row.className = "rx-item";
        row.innerHTML = `
      <div class="form-group"><label class="form-label">Medicine</label><select class="form-control rx-med" required><option value="">Select medicine</option></select></div>
      <div class="form-group"><label class="form-label">Dosage</label><input class="form-control rx-dose" required maxlength="100" placeholder="e.g. 500 mg"></div>
      <div class="form-group"><label class="form-label">Frequency</label><input class="form-control rx-frequency" required maxlength="100" placeholder="e.g. 2 times daily"></div>
      <div class="form-group"><label class="form-label">Days</label><input class="form-control rx-days" type="number" min="1" required></div>
      <div class="form-group"><label class="form-label">Quantity</label><input class="form-control rx-qty" type="number" min="1" required></div>
      <div class="form-group"><label class="form-label">Instructions</label><input class="form-control rx-instructions" required placeholder="Usage instructions"></div>
      <button type="button" class="btn btn-outline rx-remove" aria-label="Remove medicine">Remove</button>`;
        const select = row.querySelector(".rx-med");
        medications.forEach(m => select.add(new Option(`${m.medicationName} (${m.unit})`, m.medicationId)));
        row.querySelector(".rx-remove").addEventListener("click", () => {
            if ($("prescriptionItems").children.length > 1) row.remove();
        });
        $("prescriptionItems").append(row);
    }

    appointment.addEventListener("change", loadFinalizedRecords);
    $("addMedicine").addEventListener("click", addItem);
    $("prescriptionForm").addEventListener("submit", async e => {
        e.preventDefault();
        const selected = $('recordChoices').querySelector('input[name="medicalRecordId"]:checked');
        if (!appointment.value || !selected) return notify("Select an appointment and a finalized medical record.", "error");
        const items = [...$("prescriptionItems").children].map(row => ({
            medicationId: Number(row.querySelector(".rx-med").value),
            dosage: row.querySelector(".rx-dose").value.trim(),
            frequency: row.querySelector(".rx-frequency").value.trim(),
            durationDays: Number(row.querySelector(".rx-days").value),
            prescribedQuantity: Number(row.querySelector(".rx-qty").value),
            instructions: row.querySelector(".rx-instructions").value.trim()
        }));
        if (items.some(i => !i.medicationId || !i.dosage || !i.frequency || !i.durationDays || !i.prescribedQuantity || !i.instructions)) return notify("Complete every medicine field before saving.", "error");
        try {
            const result = await api("/api/doctor/prescriptions", {
                method: "POST",
                headers: {"Content-Type": "application/json"},
                body: JSON.stringify({
                    appointmentId: Number(appointment.value),
                    medicalRecordId: Number(selected.value),
                    items
                })
            });
            notify(`Prescription #${result.prescriptionId} saved. Check dispensing status in the prescription record.`, "success");
            $("prescriptionForm").reset();
            $("prescriptionItems").replaceChildren();
            addItem();
        } catch (err) {
            notify(err.message, "error");
        }
    });
    loadMedications().then(() => {
        addItem();
        loadFinalizedRecords();
    });

    // Expand the workflow guidance while the pointer is over it.
    document.querySelectorAll(".workflow-disclosure").forEach(disclosure => {
        disclosure.addEventListener("mouseenter", () => {
            disclosure.open = true;
        });

        disclosure.addEventListener("mouseleave", () => {
            disclosure.open = false;
        });
    });
})();
