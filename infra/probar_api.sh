#!/bin/bash
echo '============================================'
echo '  BATERIA DE PRUEBAS - biblioteca-api'
echo '  Alumno: jogopa03 | Variante 1'
echo '  Fecha: '$(date '+%Y-%m-%d %H:%M:%S')
echo '============================================'
echo
BASE=${1:-http://localhost:8080}
BIB_EMAIL=${BIB_EMAIL:-bibliotecario@biblioteca.local}
: "${BIB_PASSWORD:?Falta BIB_PASSWORD}"
TOKEN=$(curl -s -X POST -H "Content-Type: application/json" -d "{\"email\":\"$BIB_EMAIL\",\"password\":\"$BIB_PASSWORD\"}" "$BASE/api/auth/login" | jq -r ".token // empty")
[ -n "$TOKEN" ] || { echo "Login fallido"; exit 1; }
AUTH="Authorization: Bearer $TOKEN"
OK=0; FAIL=0; TOTAL=0

test_endpoint() {
  TOTAL=$((TOTAL+1))
  DESC="$1"; METHOD="$2"; URL="$3"; EXPECTED="$4"; BODY="$5"
  if [ -n "$BODY" ]; then
    RESP=$(curl -s -o /tmp/resp.json -w '%{http_code}' -H "$AUTH" -X "$METHOD" -H 'Content-Type: application/json' -d "$BODY" "$URL")
  else
    RESP=$(curl -s -o /tmp/resp.json -w '%{http_code}' -H "$AUTH" -X "$METHOD" "$URL")
  fi
  RBODY=$(cat /tmp/resp.json)
  if [ "$RESP" = "$EXPECTED" ]; then
    echo "[PASS] T$TOTAL $DESC -> $RESP"
    OK=$((OK+1))
  else
    echo "[FAIL] T$TOTAL $DESC -> $RESP (esperado $EXPECTED)"
    echo "       Cuerpo: $(echo $RBODY | head -c 200)"
    FAIL=$((FAIL+1))
  fi
}

echo '--- ESTADO ---'
test_endpoint 'GET /api/estado' GET "$BASE/api/estado" 200

echo
echo '--- AUTORES ---'
test_endpoint 'GET /api/autores' GET "$BASE/api/autores" 200
test_endpoint 'POST /api/autores (crear)' POST "$BASE/api/autores" 201 '{"nombre":"Test Autor","nacionalidad":"ES"}'
AUTOR_ID=$(cat /tmp/resp.json | jq -r '.id // empty')
test_endpoint 'GET /api/autores/{id}' GET "$BASE/api/autores/$AUTOR_ID" 200
test_endpoint 'PUT /api/autores/{id}' PUT "$BASE/api/autores/$AUTOR_ID" 200 '{"nombre":"Test Modificado","nacionalidad":"FR"}'
test_endpoint 'GET /api/autores/999 (404)' GET "$BASE/api/autores/999" 404

echo
echo '--- LIBROS ---'
test_endpoint 'GET /api/libros' GET "$BASE/api/libros" 200
ISBN_TEST="978$(date +%s)"
test_endpoint 'POST /api/libros (crear)' POST "$BASE/api/libros" 201 "{\"titulo\":\"Libro Test\",\"isbn\":\"$ISBN_TEST\",\"anioPublicacion\":2024,\"ejemplares\":3,\"autorId\":$AUTOR_ID}"
LIBRO_ID=$(cat /tmp/resp.json | jq -r '.id // empty')
test_endpoint 'GET /api/libros/{id}' GET "$BASE/api/libros/$LIBRO_ID" 200
ISBN_MOD="979$(date +%s)"
test_endpoint 'PUT /api/libros/{id}' PUT "$BASE/api/libros/$LIBRO_ID" 200 "{\"titulo\":\"Libro Modificado\",\"isbn\":\"$ISBN_MOD\",\"anioPublicacion\":2023,\"ejemplares\":5,\"autorId\":$AUTOR_ID}"
test_endpoint 'GET /api/libros/999 (404)' GET "$BASE/api/libros/999" 404

echo
echo '--- SOCIOS ---'
test_endpoint 'GET /api/socios' GET "$BASE/api/socios" 200
TS=$(date +%s)
test_endpoint 'POST /api/socios (crear)' POST "$BASE/api/socios" 201 "{\"nombre\":\"Socio Test\",\"email\":\"test${TS}@test.com\",\"telefono\":\"600000000\"}"
SOCIO_ID=$(cat /tmp/resp.json | jq -r '.id // empty')
test_endpoint 'GET /api/socios/{id}' GET "$BASE/api/socios/$SOCIO_ID" 200
test_endpoint 'PUT /api/socios/{id}' PUT "$BASE/api/socios/$SOCIO_ID" 200 "{\"nombre\":\"Socio Mod\",\"email\":\"mod${TS}@test.com\",\"telefono\":\"611111111\"}"
test_endpoint 'GET /api/socios/999 (404)' GET "$BASE/api/socios/999" 404

echo
echo '--- PRESTAMOS ---'
test_endpoint 'POST /api/prestamos (crear)' POST "$BASE/api/prestamos" 201 "{\"libroId\":$LIBRO_ID,\"socioId\":$SOCIO_ID}"
PREST_ID=$(cat /tmp/resp.json | jq -r '.id // empty')
test_endpoint 'GET /api/prestamos' GET "$BASE/api/prestamos" 200
test_endpoint 'GET /api/prestamos/{id}' GET "$BASE/api/prestamos/$PREST_ID" 200
test_endpoint 'POST /api/prestamos (duplicado 409)' POST "$BASE/api/prestamos" 409 "{\"libroId\":$LIBRO_ID,\"socioId\":$SOCIO_ID}"
test_endpoint 'PUT /api/prestamos/{id}/devolucion' PUT "$BASE/api/prestamos/$PREST_ID/devolucion" 200

echo
echo '--- INFORME ---'
test_endpoint 'GET /api/informes/mas-prestados?limite=5' GET "$BASE/api/informes/mas-prestados?limite=5" 200

echo
echo '--- HEADER X-Alumno ---'
HEADER=$(curl -s -D - -o /dev/null "$BASE/api/estado" | grep -i 'X-Alumno')
if echo "$HEADER" | grep -qi 'jogopa03'; then
  echo "[PASS] Header X-Alumno presente: $HEADER"
  OK=$((OK+1))
else
  echo "[FAIL] Header X-Alumno no encontrado o incorrecto: $HEADER"
  FAIL=$((FAIL+1))
fi
TOTAL=$((TOTAL+1))

echo
echo '--- LIMPIEZA (best-effort, no contabilizada) ---'
curl -s -H "$AUTH" -X PUT "$BASE/api/prestamos/$PREST_ID/devolucion" > /dev/null 2>&1
curl -s -H "$AUTH" -X DELETE "$BASE/api/socios/$SOCIO_ID" > /dev/null 2>&1
curl -s -H "$AUTH" -X DELETE "$BASE/api/libros/$LIBRO_ID" > /dev/null 2>&1
curl -s -H "$AUTH" -X DELETE "$BASE/api/autores/$AUTOR_ID" > /dev/null 2>&1
echo "(datos de test limpiados donde fue posible)"

echo
echo '============================================'
echo "  RESULTADO: $OK/$TOTAL pasados, $FAIL fallidos"
echo '============================================'
