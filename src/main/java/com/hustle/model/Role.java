package com.hustle.model;

public enum Role {
  USER,
  ADMIN,
  SUPER_ADMIN;

  public boolean isStaff() {
    return this == ADMIN || this == SUPER_ADMIN;
  }
}
