const modalAcceso = document.getElementById('modal-acceso');

modalAcceso?.addEventListener('show.bs.modal', evento => {
    const aviso = document.getElementById('motivo-acceso');
    const mensaje = evento.relatedTarget?.dataset.accesoMensaje || '';
    aviso.textContent = mensaje;
    aviso.classList.toggle('d-none', !mensaje);
});

if (modalAcceso?.dataset.reabrir === 'true') {
    bootstrap.Modal.getOrCreateInstance(modalAcceso).show();
}

function mostrarErroresRegistro(formulario, errores = {}) {
    formulario.querySelectorAll('[data-error-campo]').forEach(aviso => {
        const mensaje = errores[aviso.dataset.errorCampo] || '';
        aviso.textContent = mensaje;
        const campo = formulario.querySelector('[aria-describedby="' + aviso.id + '"]');
        campo.classList.toggle('is-invalid', Boolean(mensaje));
    });
}

function irARegistro(evento) {
    evento?.preventDefault();
    document.getElementById('pestana-registro')?.click();
}

function mostrarMensaje(id, texto, exito = false) {
    const elemento = document.getElementById(id);
    if (!elemento) {
        if (texto) window.alert(texto);
        return;
    }

    elemento.textContent = texto || '';
    elemento.classList.toggle('d-none', !texto);
    elemento.classList.toggle('alert-success', Boolean(texto) && exito);
    elemento.classList.toggle('alert-danger', Boolean(texto) && !exito);
}

async function crearCuenta(evento) {
    evento.preventDefault();
    const formulario = evento.currentTarget;
    mostrarErroresRegistro(formulario);
    mostrarMensaje('registro-error', '');
    mostrarMensaje('registro-aviso', '');

    const nombre = document.getElementById('registro-nombre')?.value.trim();
    const correo = document.getElementById('registro-correo')?.value.trim().toLowerCase();
    const telefono = document.getElementById('registro-telefono')?.value.trim();
    const clave = document.getElementById('registro-clave')?.value;
    const repetirClave = document.getElementById('registro-clave-repetida')?.value;

    try {
        const respuesta = await fetch(formulario.dataset.url, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json', [formulario.dataset.csrfHeader]: formulario.dataset.csrf },
            body: JSON.stringify({ nombre, correo, telefono, clave, repetirClave })
        });

        if (!respuesta.ok) {
            const error = await respuesta.json().catch(() => ({}));
            if (error.campos && Object.keys(error.campos).length > 0) {
                mostrarErroresRegistro(formulario, error.campos);
            } else {
                mostrarMensaje('registro-error', error.mensaje || 'No se pudo crear la cuenta. Inténtalo nuevamente.');
            }
            return false;
        }

        mostrarMensaje('acceso-aviso', '¡Cuenta creada! Ya puedes iniciar sesión con tus datos.', true);
        document.getElementById('formulario-registro')?.reset();
        window.setTimeout(() => {
            document.getElementById('pestana-acceso')?.click();
            document.getElementById('correo')?.focus();
        }, 900);
    } catch (error) {
        mostrarMensaje('registro-error', 'No se pudo conectar con el servidor.');
    }

    return false;
}
