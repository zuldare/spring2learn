package com.spring2learn.box.boottest;

import java.time.LocalDate;

public record Membership(String athlete, String plan, LocalDate validUntil) {
}
