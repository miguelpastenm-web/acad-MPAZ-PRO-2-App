#!/usr/bin/env bash
# Precarga el catálogo de ms-contenidos con objetivos de aprendizaje de 2.° Básico.
# Datos ficticios con textos propios: 3 objetivos por asignatura
# (autorizados con 2 actividades cada uno; uno por asignatura queda en borrador, salvo Ciencias Naturales).
#
# Uso (con ms-contenidos en marcha, ver README):
#   bash docs/seed-objetivos.sh
# Otra dirección:   CONTENIDOS_URL=http://localhost:9082 bash docs/seed-objetivos.sh
# Cargar de nuevo aunque ya existan objetivos:   FORZAR=1 bash docs/seed-objetivos.sh

set -euo pipefail

URL="${CONTENIDOS_URL:-http://localhost:9082}"
# ms-contenidos exige identificar al usuario; solo la UTP (id 3 en los usuarios de prueba) crea el catálogo.
UTP=(-H "X-Usuario-Id: ${UTP_ID:-3}" -H "X-Rol: UTP")

existentes="$(curl -sf "${UTP[@]}" "$URL/api/objetivos")" || {
  echo "No se pudo conectar con ms-contenidos en $URL." >&2
  echo "Levanta la base (docker compose up -d) y el servicio (./mvnw spring-boot:run)." >&2
  exit 1
}
if [ "$existentes" != "[]" ] && [ "${FORZAR:-0}" != "1" ]; then
  echo "ms-contenidos ya tiene objetivos. No se carga nada (usa FORZAR=1 para repetir)."
  exit 0
fi

# crear_objetivo <asignaturaId> <codigo> <descripcion> <autorizado>  -> imprime el id creado
crear_objetivo() {
  local id
  id=$(curl -sf -X POST "$URL/api/objetivos" "${UTP[@]}" -H 'Content-Type: application/json' \
    -d "{\"asignaturaId\":$1,\"codigoMineduc\":\"$2\",\"descripcion\":\"$3\",\"autorizado\":$4}" \
    | sed -n 's/.*"id": *\([0-9]*\).*/\1/p')
  [ -n "$id" ] || { echo "No se pudo crear el objetivo $2." >&2; exit 1; }
  echo "$id"
}

# crear_actividad <oaId> <titulo> <pregunta> <correcta> <incorrecta1> <incorrecta2> <incorrecta3>
crear_actividad() {
  curl -sf -o /dev/null -X POST "$URL/api/actividades" "${UTP[@]}" -H 'Content-Type: application/json' \
    -d "{\"oaId\":$1,\"titulo\":\"$2\",\"tipoDesafio\":\"opcion\",\"pregunta\":\"$3\",\"respuestaCorrecta\":\"$4\",\"alternativaIncorrecta1\":\"$5\",\"alternativaIncorrecta2\":\"$6\",\"alternativaIncorrecta3\":\"$7\"}"
}

# --- 1 · Lenguaje y Comunicación ---
oa=$(crear_objetivo 1 "LE02 OA 01" "Leer palabras sencillas con apoyo de imágenes" true)
crear_actividad "$oa" "La casa" "¿Qué palabra nombra el dibujo de una casa?" "casa" "mesa" "cama" "masa"
crear_actividad "$oa" "El gato" "¿Con qué letra empieza la palabra gato?" "g" "p" "t" "m"
oa=$(crear_objetivo 1 "LE02 OA 02" "Comprender textos breves leídos en voz alta" true)
crear_actividad "$oa" "Ana y su perro" "Ana pasea con su perro. ¿Quién pasea con Ana?" "su perro" "su gato" "su mamá" "su amigo"
crear_actividad "$oa" "La lluvia" "Llueve y Pedro usa paraguas. ¿Para qué lo usa?" "para no mojarse" "para jugar" "para dormir" "para comer"
crear_objetivo 1 "LE02 OA 03" "Escribir oraciones cortas sobre su día (borrador)" false >/dev/null

# --- 2 · Matemática ---
oa=$(crear_objetivo 2 "MA02 OA 01" "Sumar números hasta el 20" true)
crear_actividad "$oa" "Sumas simples" "¿Cuánto es 8 + 5?" "13" "12" "14" "15"
crear_actividad "$oa" "Suma de frutas" "Hay 6 manzanas y llegan 7 más. ¿Cuántas hay?" "13" "11" "14" "12"
oa=$(crear_objetivo 2 "MA02 OA 02" "Restar números hasta el 20" true)
crear_actividad "$oa" "Restas simples" "¿Cuánto es 15 - 6?" "9" "8" "10" "11"
crear_actividad "$oa" "Los lápices" "Tengo 12 lápices y regalo 4. ¿Cuántos me quedan?" "8" "7" "9" "6"
crear_objetivo 2 "MA02 OA 03" "Reconocer figuras geométricas (borrador)" false >/dev/null

# --- 3 · Ciencias Naturales ---
oa=$(crear_objetivo 3 "CN02 OA 01" "Reconocer partes de las plantas" true)
crear_actividad "$oa" "Partes de la planta" "¿Qué parte de la planta absorbe agua del suelo?" "la raíz" "la hoja" "la flor" "el fruto"
crear_actividad "$oa" "Las hojas" "¿Qué color tienen casi siempre las hojas sanas?" "verde" "azul" "negro" "rojo"
oa=$(crear_objetivo 3 "CN02 OA 02" "Observar y describir animales de su entorno" true)
crear_actividad "$oa" "Animales" "¿Cuál de estos animales tiene plumas?" "el pájaro" "el perro" "el pez" "el caballo"
crear_actividad "$oa" "Los sentidos" "¿Qué sentido usan los perros para conocer su entorno?" "el olfato" "el gusto" "la vista de color" "el tacto del pelo"
oa=$(crear_objetivo 3 "CN02 OA 03" "Observar y describir al perro como animal doméstico" true)
crear_actividad "$oa" "El perro en casa" "¿Por qué decimos que el perro es un animal doméstico?" "porque vive con las personas" "porque vive en el mar" "porque vuela" "porque vive solo en el bosque"
crear_actividad "$oa" "Cuidar al perro" "¿Qué necesita un perro para estar sano?" "comida, agua y cariño" "solo juguetes" "dormir en la calle" "nada de agua"

# --- 4 · Historia y Geografía ---
oa=$(crear_objetivo 4 "HI02 OA 01" "Ubicar lugares importantes de su comunidad" true)
crear_actividad "$oa" "Mi comunidad" "¿En qué lugar aprendemos y jugamos con compañeros?" "la escuela" "el hospital" "el banco" "el aeropuerto"
crear_actividad "$oa" "Lugares" "¿Dónde compramos pan y frutas en el barrio?" "en el almacén" "en la biblioteca" "en la plaza" "en la escuela"
oa=$(crear_objetivo 4 "HI02 OA 02" "Reconocer derechos y deberes en el curso" true)
crear_actividad "$oa" "En el curso" "¿Qué debemos hacer cuando un compañero habla?" "escucharlo" "interrumpirlo" "taparnos los oídos" "irnos"
crear_actividad "$oa" "Respeto" "¿Cuál es una forma amable de pedir algo?" "decir por favor" "gritar" "quitarlo" "llorar"
crear_objetivo 4 "HI02 OA 03" "Usar nociones de ubicación: arriba, abajo, cerca, lejos (borrador)" false >/dev/null

echo "Listo: 12 objetivos (9 autorizados, 3 en borrador) y 18 actividades cargados en $URL."
echo "Ahora entra como Docente, elige tu asignatura y asigna los objetivos al curso."
