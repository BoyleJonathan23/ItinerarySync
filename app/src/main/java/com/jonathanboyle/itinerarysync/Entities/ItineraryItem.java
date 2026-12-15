package com.jonathanboyle.itinerarysync.Entities;

import androidx.room.PrimaryKey;

public abstract class ItineraryItem {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String title;
    private String startDate;
    private boolean isSynced = false;
    private boolean isPendingDelete = false;
    private boolean isDirty = false;

    public ItineraryItem(int id, String title, String startDate) {
        this.id = id;
        this.title = title;
        this.startDate = startDate;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public abstract String getSummaryDetails();

    public boolean isSynced() {
        return isSynced;
    }

    public void setSynced(boolean synced) {
        isSynced = synced;
    }

    public boolean isPendingDelete() {
        return isPendingDelete;
    }

    public void setPendingDelete(boolean pendingDelete) {
        isPendingDelete = pendingDelete;
    }

    public boolean isDirty() {
        return isDirty;
    }

    public void setDirty(boolean dirty) {
        isDirty = dirty;
    }
}

