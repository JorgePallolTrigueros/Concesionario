'use strict';

const gama = [
  { nombre: 'Alba GT', foto: 'alba.jpg', tipo: 'Gran turismo', autonomia: 620, potencia: 480, tiempo: '3,8', plazas: 4, maletero: 360, alt: 'Alba GT rojo junto al Mediterráneo' },
  { nombre: 'Bruma X', foto: 'bruma.jpg', tipo: 'SUV', autonomia: 540, potencia: 390, tiempo: '5,2', plazas: 7, maletero: 670, alt: 'Bruma X verde frente a un lago de montaña' },
  { nombre: 'Cima S', foto: 'cima.jpg', tipo: 'Compacto', autonomia: 410, potencia: 195, tiempo: '7,1', plazas: 5, maletero: 315, alt: 'Cima S blanco perla en un patio de terracota' }
];

const buscar = selector => document.querySelector(selector);
const portfolio = document.documentElement.hasAttribute('data-portfolio');
const escena = buscar('.escena');
const lista = buscar('#modelos');
const comparativa = buscar('#comparativa');
const solicitud = buscar('#solicitud');
const formulario = buscar('form');
const campos = formulario.elements;
const enviar = buscar('[type="submit"]');
const ejemplo = buscar('.ejemplo');
const aviso = buscar('#aviso');
const error = buscar('#error');
const confirmacion = buscar('#confirmacion');
let actual = 0;
let guardando = false;
let demo = portfolio;

function crear(tipo, texto) {
  const elemento = document.createElement(tipo);
  if (texto) elemento.textContent = texto;
  return elemento;
}

function foto(modelo, alt = '') {
  const imagen = new Image();
  imagen.src = modelo.foto;
  imagen.alt = alt;
  return imagen;
}

function elegir(indice) {
  actual = (indice + gama.length) % gama.length;
  const modelo = gama[actual];
  escena.replaceChildren(foto(modelo, modelo.alt));
  buscar('h1').textContent = modelo.nombre;
  buscar('#serie').textContent = modelo.tipo + ' eléctrico';
  buscar('#autonomia').textContent = modelo.autonomia + ' km';
  buscar('#potencia').textContent = modelo.potencia + ' CV';
  buscar('#aceleracion').textContent = modelo.tiempo + ' s';
  buscar('#contador').textContent = '0' + (actual + 1) + ' / 03';
  [...lista.children].forEach((boton, i) => boton.setAttribute('aria-pressed', String(i === actual)));
  if (!matchMedia('(prefers-reduced-motion: reduce)').matches) {
    buscar('.ficha').animate([{opacity: .3}, {opacity: 1}], {duration: 380});
  }
}

function botonModelo(modelo, indice, compacto) {
  const boton = crear('button');
  const rotulo = crear('span');
  rotulo.append(crear('strong', modelo.nombre));
  if (!compacto) {
    boton.className = 'modelo';
    boton.setAttribute('aria-pressed', String(indice === actual));
    rotulo.append(crear('small', modelo.tipo));
  }
  boton.append(foto(modelo), rotulo);
  boton.addEventListener('click', () => {
    elegir(indice);
    if (compacto) comparativa.close();
    buscar('#gama').scrollIntoView({block: 'nearest'});
  });
  return boton;
}

function comparar() {
  const tabla = crear('table');
  const titulos = tabla.createTHead().insertRow();
  titulos.append(crear('th', 'Modelo'));
  gama.forEach((modelo, i) => {
    const celda = crear('th');
    celda.scope = 'col';
    celda.append(botonModelo(modelo, i, true));
    titulos.append(celda);
  });
  const cuerpo = tabla.createTBody();
  for (const [titulo, campo, unidad] of [
    ['Autonomía', 'autonomia', ' km'], ['Potencia', 'potencia', ' CV'],
    ['0 a 100 km/h', 'tiempo', ' s'], ['Plazas', 'plazas', ''], ['Maletero', 'maletero', ' l']
  ]) {
    const fila = cuerpo.insertRow();
    const cabecera = crear('th', titulo);
    cabecera.scope = 'row';
    fila.append(cabecera);
    for (const modelo of gama) fila.insertCell().textContent = modelo[campo] + unidad;
  }
  buscar('#tabla').replaceChildren(tabla);
  comparativa.showModal();
}

function dentroDe(dias) {
  const fecha = new Date();
  fecha.setDate(fecha.getDate() + dias);
  return [fecha.getFullYear(), String(fecha.getMonth()+1).padStart(2,'0'), String(fecha.getDate()).padStart(2,'0')].join('-');
}

async function abrirSolicitud() {
  campos.modelo.value = gama[actual].nombre;
  campos.fecha.min = dentroDe(1);
  campos.fecha.max = dentroDe(90);
  enviar.disabled = ejemplo.hidden = true;
  aviso.textContent = 'Comprobando disponibilidad…';
  solicitud.showModal();
  if (!portfolio) {
    try {
      const estado = await fetch('/api/estado', {cache: 'no-store', signal: AbortSignal.timeout(8000)});
      if (!estado.ok) throw new Error();
      const datos = await estado.json();
      if (typeof datos.demo !== 'boolean') throw new Error();
      demo = datos.demo;
    } catch {
      aviso.textContent = 'El servicio de solicitudes no está disponible. Puedes seguir explorando los modelos.';
      return;
    }
  }
  aviso.textContent = portfolio ? 'Simulación sin conexión. Usa datos ficticios. Nada se envía ni se guarda.'
    : demo ? 'Demo local. Usa datos ficticios. Las solicitudes se borran al reiniciar el servidor.'
    : 'El concesionario guardará tus datos para gestionar esta solicitud. La fecha queda pendiente de confirmación.';
  ejemplo.hidden = !demo;
  enviar.textContent = portfolio ? 'Simular solicitud' : 'Enviar solicitud';
  enviar.disabled = false;
}

async function guardar(datos) {
  const opciones = {credentials: 'same-origin', cache: 'no-store', redirect: 'error'};
  const sesion = await fetch('/api/csrf', {...opciones, signal: AbortSignal.timeout(8000)});
  if (!sesion.ok) throw new Error();
  const {token, headerName} = await sesion.json();
  if (headerName !== 'X-CSRF-TOKEN' || !token) throw new Error();
  const respuesta = await fetch('/api/pruebas', {
    ...opciones, method: 'POST', signal: AbortSignal.timeout(12000),
    headers: {'Content-Type': 'application/json', [headerName]: token},
    body: JSON.stringify(datos)
  });
  if (respuesta.status === 201) return true;
  error.textContent = respuesta.status === 400 ? 'Revisa los datos y la fecha elegida.'
    : respuesta.status === 403 ? 'La sesión ha caducado. Vuelve a pulsar Enviar solicitud.'
    : 'El servicio no pudo registrar tu solicitud. Inténtalo más tarde.';
  return false;
}

formulario.addEventListener('submit', async evento => {
  evento.preventDefault();
  if (guardando || enviar.disabled) return;
  error.textContent = '';
  for (const campo of [campos.nombre, campos.apellidos, campos.correo]) campo.value = campo.value.trim();
  if (!formulario.reportValidity()) return;
  const datos = Object.fromEntries(new FormData(formulario));
  guardando = enviar.disabled = true;
  try {
    if (!portfolio && !await guardar(datos)) return;
    const fecha = new Date(datos.fecha + 'T12:00:00').toLocaleDateString('es-ES', {dateStyle: 'long'});
    const texto = portfolio ? 'Simulación completada' : demo ? 'Solicitud de prueba guardada en la demo local' : 'Solicitud recibida';
    buscar('#resultado').textContent = texto + ' para ' + datos.modelo + ' el ' + fecha + '. ' +
      (demo ? 'Esta demostración no reserva una cita real.' : 'La fecha está pendiente de confirmación.');
    formulario.hidden = true;
    confirmacion.hidden = false;
    confirmacion.focus();
  } catch {
    error.textContent = 'Se perdió la conexión. No se pudo confirmar la recepción de la solicitud.';
  } finally {
    guardando = enviar.disabled = false;
  }
});

ejemplo.addEventListener('click', () => {
  campos.nombre.value = 'Vera';
  campos.apellidos.value = 'Monteluz';
  campos.correo.value = 'vera@example.org';
  campos.fecha.value = dentroDe(7);
  error.textContent = '';
});
for (const campo of [campos.nombre, campos.apellidos]) {
  campo.pattern = "\\p{L}[\\p{L}\\p{M} .’'\\-]*";
  campo.title = 'Usa letras, espacios, guiones, puntos o apóstrofos.';
}
campos.correo.pattern = '[^@\\s]+@[^@\\s]+\\.[^@\\s]+';
for (const [i, modelo] of gama.entries()) {
  lista.append(botonModelo(modelo, i, false));
  campos.modelo.add(new Option(modelo.nombre, modelo.nombre));
}
buscar('#anterior').onclick = () => elegir(actual - 1);
buscar('#siguiente').onclick = () => elegir(actual + 1);
buscar('.pedir').onclick = abrirSolicitud;
for (const boton of document.querySelectorAll('.comparar')) boton.onclick = comparar;
for (const boton of document.querySelectorAll('.cerrar, .cerrar-fin')) {
  boton.onclick = () => { if (!guardando) boton.closest('dialog').close(); };
}
solicitud.oncancel = evento => { if (guardando) evento.preventDefault(); };
solicitud.onclose = () => {
  formulario.reset();
  formulario.hidden = false;
  confirmacion.hidden = true;
  error.textContent = '';
};
buscar('#retorno').hidden = !portfolio;
