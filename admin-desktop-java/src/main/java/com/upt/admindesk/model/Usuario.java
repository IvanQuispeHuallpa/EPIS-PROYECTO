package com.upt.admindesk.model;

// ponytail: JDK record — no Lombok, no boilerplate
public record Usuario(
    Long id,
    String nombre,
    String apellidos,
    String email,
    String tipoUsuario,
    String documento,
    String telefono,
    String codigoAlumno,
    Boolean activo
) {}
