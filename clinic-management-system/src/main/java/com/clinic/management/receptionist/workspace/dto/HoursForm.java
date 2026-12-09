package com.clinic.management.receptionist.workspace.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Seven rows (Monday-Sunday) edited together on one page. */
public class HoursForm {

    private List<HourRow> rows = new ArrayList<>();

    /** Ticked by the user to save even though some appointments are affected. */
    private boolean confirmAffected;

    public List<HourRow> getRows() { return rows; }
    public void setRows(List<HourRow> rows) { this.rows = rows; }
    public boolean isConfirmAffected() { return confirmAffected; }
    public void setConfirmAffected(boolean confirmAffected) { this.confirmAffected = confirmAffected; }

    public static class HourRow {

        private DayOfWeek dayOfWeek;
        private boolean closed;

        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
        private LocalTime openingTime;

        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
        private LocalTime closingTime;

        public DayOfWeek getDayOfWeek() { return dayOfWeek; }
        public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }
        public boolean isClosed() { return closed; }
        public void setClosed(boolean closed) { this.closed = closed; }
        public LocalTime getOpeningTime() { return openingTime; }
        public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }
        public LocalTime getClosingTime() { return closingTime; }
        public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }
    }
}
