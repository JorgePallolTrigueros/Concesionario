'use strict';

// Solo distribuye el catálogo público. La copia estática nunca consulta la API.
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const origen = path.resolve(__dirname, '../src/main/resources/static');
const destino = path.resolve(__dirname, '../dist');
const csp = "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'none'; base-uri 'none'; form-action 'none'";
const html = fs.readFileSync(path.join(origen, 'index.html'), 'utf8')
  .replace('<html lang="es">', '<html lang="es" data-portfolio>')
  .replace('<head>', '<head>\n  <meta http-equiv="Content-Security-Policy" content="' + csp + '">');

assert(html.includes('data-portfolio') && html.includes(csp), 'Revisa la plantilla antes de publicar');
fs.mkdirSync(destino, {recursive: true});
for (const archivo of ['vertice.js', 'vertice.css', 'vertice.svg', 'alba.jpg', 'bruma.jpg', 'cima.jpg']) {
  fs.copyFileSync(path.join(origen, archivo), path.join(destino, archivo));
}
fs.writeFileSync(path.join(destino, 'index.html'), html);
console.log('Demo en', destino);
