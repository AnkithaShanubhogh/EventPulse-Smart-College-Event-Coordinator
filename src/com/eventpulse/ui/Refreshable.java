package com.eventpulse.ui;

/** Screens implement this so MainFrame can refresh them each time they appear. */
public interface Refreshable {

    void onShow();
}
