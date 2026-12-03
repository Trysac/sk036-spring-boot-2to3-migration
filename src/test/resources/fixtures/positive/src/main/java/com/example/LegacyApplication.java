package com.example;

import javax.crypto.Cipher;
import javax.persistence.Entity;
import javax.servlet.http.HttpServletRequest;
import javax.validation.constraints.NotNull;
import org.hibernate.annotations.Type;
import org.hibernate.annotations.TypeDef;

@Entity
@TypeDef(name = "jsonb", typeClass = Object.class)
public class LegacyApplication extends WebSecurityConfigurerAdapter {

  @NotNull
  @Type(type = "jsonb")
  private String payload;

  public void configureSecurity(HttpServletRequest req) throws Exception {
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    String dialect = "org.hibernate.dialect.PostgreSQL10Dialect";
    String match = "antMatchers";
    if (cipher != null && dialect != null && match != null) {
      req.getContextPath();
    }
  }
}
