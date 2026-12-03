package com.example.greenbyte.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Entity

@Getter
@Setter

@Table(name = "`user`")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre no puede estar vacío")
    @Column(nullable = false)
    @Size(max = 255, message = "El nombre puede tener hasta 255 caracteres")
    @Pattern(regexp = "^(?=.{1,255}$)(?!.*\\s{2})[a-zA-ZÀ-ÿ'\\s-]+$", message = "El nombre solo puede contener letras y espacios simples")
    private String nombre;

    @NotBlank(message = "El teléfono no puede estar vacío")
    @Column(nullable = false)
    @Size(max = 255, message = "El teléfono puede tener hasta 255 caracteres")
    @Pattern(regexp = "^(?!.*\\s{2})[\\d\\+\\-\\s]+$", message = "El teléfono no puede tener espacios seguidos")
    private String telefono;

    @NotNull(message = "El nivel de acceso no puede estar vacío")
    @Column(nullable = false, length = 1)
    private Character acceso = 'U';

    @Email(message = "El correo debe ser válido")
    @NotBlank(message = "El correo no puede estar vacío")
    @Column(unique = true, nullable = false)
    @Size(max = 255, message = "El correo puede tener hasta 255 caracteres")
    private String correo;

    @NotBlank(message = "La clave no puede estar vacía")
    @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String clave;

    public User() {
        this.acceso = 'U';
    }
}
