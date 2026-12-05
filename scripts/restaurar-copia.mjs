#!/usr/bin/env node
// Restaura una copia de club_prod hecha con Dumpling en el MySQL local de Docker Compose (#96).
//
// Uso, desde la raíz del repositorio y con `docker compose up -d` en marcha:
//   node scripts/restaurar-copia.mjs <carpeta con los .sql> [base]
//   node scripts/restaurar-copia.mjs <carpeta con los .sql> [base] --solo-sql > restaurar.sql
//
// La carpeta es la copia ya descifrada y descomprimida (guía: docs/07-desarrollo/despliegue.md,
// «Restaurar una copia»). Carga el esquema y después los datos en una base nueva (club_restore por
// defecto) y termina con las filas de cada tabla, para compararlas con producción. Si la base ya
// existe, no toca nada: no se puede pisar club_dev por error. Con --solo-sql escribe el SQL en la
// salida en lugar de cargarlo.
//
// La contraseña de root la pone el propio contenedor (MYSQL_ROOT_PASSWORD): no pasa por la consola.

import { spawn } from 'node:child_process';
import { readdirSync, readFileSync, statSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const args = process.argv.slice(2);
const onlySql = args.includes('--solo-sql');
const [folder, database = 'club_restore'] = args.filter((a) => a !== '--solo-sql');

function fail(message) {
  console.error(message);
  process.exit(2);
}

if (!folder) {
  fail('Uso: node scripts/restaurar-copia.mjs <carpeta con los .sql> [base] [--solo-sql]');
}
if (!/^[a-z_][a-z0-9_]{0,63}$/.test(database)) {
  fail(`La base tiene que ser un nombre en minúsculas, números y _: «${database}»`);
}
if (!statSync(folder, { throwIfNoEntry: false })?.isDirectory()) {
  fail(`No existe la carpeta «${folder}»`);
}

// Dumpling deja <base>-schema-create.sql (la base), <base>.<tabla>-schema.sql (cada tabla) y
// <base>.<tabla>.<número>.sql (los datos, en uno o varios ficheros). La base de origen no se usa:
// todo va a la base nueva.
const files = readdirSync(folder).sort();
const schemas = files.filter((f) => /^[^.]+\.[^.]+-schema\.sql$/.test(f));
const data = files.filter((f) => /^[^.]+\.[^.]+\.\d+\.sql$/.test(f));
if (schemas.length === 0) {
  fail(`«${folder}» no tiene ficheros de esquema de Dumpling (<base>.<tabla>-schema.sql)`);
}
const tables = schemas.map((f) => f.replace(/^[^.]+\./, '').replace(/-schema\.sql$/, ''));
for (const table of tables) {
  if (!/^[A-Za-z0-9_]+$/.test(table)) fail(`Nombre de tabla inesperado: «${table}»`);
}

const read = (f) => readFileSync(join(folder, f), 'utf8').trimEnd();
const sql = [
  `-- Restauración de ${folder} en ${database} (scripts/restaurar-copia.mjs)`,
  `CREATE DATABASE \`${database}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`,
  `USE \`${database}\`;`,
  // Los datos llegan tabla a tabla en orden alfabético, no en el de las claves ajenas
  'SET FOREIGN_KEY_CHECKS = 0;',
  ...schemas.map((f) => `-- ${f}\n${read(f)}`),
  ...data.map((f) => `-- ${f}\n${read(f)}`),
  'SET FOREIGN_KEY_CHECKS = 1;',
  `SELECT 'tabla', 'filas'`,
  ...tables.map((t) => `UNION ALL SELECT '${t}', COUNT(*) FROM \`${t}\``),
  ';',
  '',
].join('\n');

if (onlySql) {
  process.stdout.write(sql);
  process.exit(0);
}

console.log(`Restaurando ${tables.length} tablas (${data.length} ficheros de datos) en «${database}»…`);
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const mysql = spawn(
  'docker',
  [
    'compose',
    'exec',
    '-T',
    'mysql',
    'sh',
    '-c',
    'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 --batch --skip-column-names',
  ],
  { cwd: root, stdio: ['pipe', 'inherit', 'inherit'] },
);
mysql.on('error', (error) => fail(`No se pudo ejecutar docker: ${error.message}`));
mysql.on('close', (code) => {
  if (code === 0) {
    // Sin comillas dobles dentro: PowerShell 5.1 las quita al pasar el comando a docker
    console.log(
      `Hecho. Para borrarla: 'DROP DATABASE ${database};' | docker compose exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot'`,
    );
  } else {
    console.error(`MySQL terminó con el código ${code}: la restauración no está completa.`);
  }
  process.exit(code ?? 1);
});
mysql.stdin.end(sql);
