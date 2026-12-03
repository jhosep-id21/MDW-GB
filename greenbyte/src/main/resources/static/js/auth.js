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
