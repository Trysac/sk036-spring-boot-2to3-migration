package com.example;

import jakarta.persistence.Entity;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotNull;

@Entity
public class ModernApplication {

  @NotNull
  private String payload;

  public String handle(HttpServletRequest request) {
    return request.getContextPath() + payload;
  }
}
