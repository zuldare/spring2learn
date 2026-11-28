package com.spring2learn.box.scan.payments;

/** An optional collaborator: no bean implements it in this app. */
public interface LoyaltyProgram {
    int pointsFor(String athlete);
}
