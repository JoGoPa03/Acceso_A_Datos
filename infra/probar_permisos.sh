#!/bin/bash
# Pruebas propias de permisos y de la variante 1. No sustituye a probar_seguridad.sh (Florida Oberta).
# Uso: BIB_PASSWORD='...' MINUTOS=30 bash probar_permisos.sh http://127.0.0.1:8080
BASE=${1:-http://127.0.0.1:8080}
BIB_EMAIL=${BIB_EMAIL:-bibliotecario@biblioteca.local}
: "${BIB_PASSWORD:?Falta BIB_PASSWORD}"
MINUTOS=${MINUTOS:-30}
S=$(date +%s)
R=$(mktemp); H=$(mktemp); trap 'rm -f "$R" "$H"' EXIT
OK=0; KO=0

cumple() { if [ "$2" = "$3" ]; then OK=$((OK+1)); echo "[PASS] $1 -> $3"; else KO=$((KO+1)); echo "[FAIL] $1 -> $3 (esperado $2) $(head -c 200 "$R")"; fi; }
# pide METODO RUTA TOKEN CUERPO: deja el cuerpo en $R, las cabeceras en $H y el estado en $C
pide() {
  local a=(-s -o "$R" -D "$H" -w '%{http_code}' -X "$1")
  [ -n "$3" ] && a+=(-H "Authorization: Bearer $3")
  [ -n "$4" ] && a+=(-H 'Content-Type: application/json' -d "$4")
  C=$(curl "${a[@]}" "$BASE$2")
}
t() { pide "$3" "$4" "$5" "$6"; cumple "$2" "$1" "$C"; }
texto() { sed -n "s/.*\"$1\":\"\([^\"]*\)\".*/\1/p" "$R"; }
numero() { sed -n "s/.*\"$1\":\([0-9]*\).*/\1/p" "$R"; }
hay() { grep -qi -- "$2" "$1" && echo si || echo no; }

echo '--- Sin token ---'
for p in /api/estado /api/autores /api/libros /api/autores/1/libros '/api/libros?genero=Novela'; do t 200 "GET $p" GET "$p"; done
for p in /api/auth/yo /api/socios /api/socios/1 /api/socios/1/prestamos /api/prestamos /api/prestamos/1; do t 401 "GET $p" GET "$p"; done
t 401 'POST autor' POST /api/autores '' '{"nombre":"X"}'
t 401 'DELETE libro' DELETE /api/libros/1
t 401 'POST prestamo' POST /api/prestamos '' '{"libroId":1,"socioId":1}'
cumple '401 lleva X-Alumno' si "$(hay "$H" '^X-Alumno:')"
cumple '401 lleva WWW-Authenticate' si "$(hay "$H" '^WWW-Authenticate: Bearer')"
for c in marcaTemporal estado error mensaje ruta detalles; do cumple "401 incluye $c" si "$(hay "$R" "\"$c\"")"; done
t 401 'Token manipulado' GET /api/auth/yo aaa.bbb.ccc

echo '--- Login ---'
t 400 'Login sin password' POST /api/auth/login '' "{\"email\":\"$BIB_EMAIL\"}"
t 401 'Password incorrecta' POST /api/auth/login '' "{\"email\":\"$BIB_EMAIL\",\"password\":\"mala12345\"}"; M1=$(texto mensaje)
t 401 'Email inexistente' POST /api/auth/login '' '{"email":"nadie@x.es","password":"mala12345"}'
cumple 'Mismo mensaje' "$M1" "$(texto mensaje)"
cumple 'Login 401 lleva WWW-Authenticate' si "$(hay "$H" '^WWW-Authenticate: Bearer')"
t 200 'Login bibliotecario' POST /api/auth/login '' "{\"email\":\"$BIB_EMAIL\",\"password\":\"$BIB_PASSWORD\"}"; B=$(texto token)

echo '--- Datos ---'
t 201 'Autor' POST /api/autores "$B" '{"nombre":"Autor permisos"}'; AUT=$(numero id)
t 201 'Libro' POST /api/libros "$B" "{\"isbn\":\"979$S\",\"titulo\":\"Permisos\",\"ejemplares\":3,\"autorId\":$AUT}"; LIB=$(numero id)
t 201 'Socia A (email con mayusculas)' POST /api/socios "$B" "{\"nombre\":\"A\",\"email\":\"Perm.A$S@test.com\"}"; A=$(numero id)
t 201 'Socio B' POST /api/socios "$B" "{\"nombre\":\"B\",\"email\":\"perm.b$S@test.com\"}"; BB=$(numero id)

echo '--- Registro (politica variante 1) ---'
EA="perm.a$S@test.com"
t 400 'VARIANTE politica: 7 caracteres' POST /api/auth/registro '' "{\"email\":\"$EA\",\"password\":\"abcde12\"}"
t 400 'VARIANTE politica: sin digito' POST /api/auth/registro '' "{\"email\":\"$EA\",\"password\":\"abcdefgh\"}"
t 400 'Mas de 72 bytes' POST /api/auth/registro '' "{\"email\":\"$EA\",\"password\":\"$(printf 'a1%.0s' {1..40})\"}"
t 400 'Email de nadie' POST /api/auth/registro '' "{\"email\":\"no$S@test.com\",\"password\":\"abcdefg1\"}"
t 201 'VARIANTE politica: 8 con digito; rol del cuerpo ignorado' POST /api/auth/registro '' "{\"email\":\"$EA\",\"password\":\"abcdefg1\",\"rol\":\"BIBLIOTECARIO\"}"
cumple 'Rol SOCIO' SOCIO "$(texto rol)"
cumple 'Email en minusculas' "$EA" "$(texto email)"
cumple 'Respuesta sin hash' no "$(hay "$R" '\$2a\$\|hash\|password')"
t 409 'Cuenta repetida' POST /api/auth/registro '' "{\"email\":\"$EA\",\"password\":\"abcdefg1\"}"
t 200 'Login socia A' POST /api/auth/login '' "{\"email\":\"${EA^^}\",\"password\":\"abcdefg1\"}"; TA=$(texto token)
cumple 'VARIANTE duracion (s)' $((MINUTOS*60)) "$(numero expiraEnSegundos)"
t 401 'Password de mas de 72 bytes en login' POST /api/auth/login '' "{\"email\":\"$EA\",\"password\":\"$(printf 'a1%.0s' {1..40})\"}"
t 200 'GET yo' GET /api/auth/yo "$TA"; cumple 'yo: socioId' "$A" "$(numero socioId)"

echo '--- Por funcion ---'
t 403 'Socia crea autor' POST /api/autores "$TA" '{"nombre":"X"}'
cumple '403 lleva X-Alumno' si "$(hay "$H" '^X-Alumno:')"
t 403 'Socia modifica libro' PUT "/api/libros/$LIB" "$TA" '{}'
t 403 'Socia lista socios' GET /api/socios "$TA"
t 403 'Socia crea socio' POST /api/socios "$TA" '{}'
t 403 'Socia lista prestamos' GET /api/prestamos "$TA"
t 403 'Socia en ruta desconocida' GET /api/otra "$TA"
t 404 'Bibliotecario en ruta desconocida' GET /api/otra "$B"

echo '--- Por objeto ---'
t 200 'A ve su ficha' GET "/api/socios/$A" "$TA"
t 403 'A no ve la de B' GET "/api/socios/$BB" "$TA"
t 200 'A ve sus prestamos' GET "/api/socios/$A/prestamos" "$TA"
t 403 'A no ve los de B' GET "/api/socios/$BB/prestamos" "$TA"
t 403 'A no presta a nombre de B' POST /api/prestamos "$TA" "{\"libroId\":$LIB,\"socioId\":$BB}"
t 201 'A presta al suyo' POST /api/prestamos "$TA" "{\"libroId\":$LIB,\"socioId\":$A}"; PA=$(numero id)
t 201 'Bibliotecario presta a B' POST /api/prestamos "$B" "{\"libroId\":$LIB,\"socioId\":$BB}"; PB=$(numero id)
t 200 'A ve su prestamo' GET "/api/prestamos/$PA" "$TA"
t 403 'A no ve el de B' GET "/api/prestamos/$PB" "$TA"
t 403 'A no devuelve' PUT "/api/prestamos/$PA/devolucion" "$TA"
t 200 'Bibliotecario ve todo' GET "/api/prestamos/$PA" "$B"
t 200 'Bibliotecario devuelve' PUT "/api/prestamos/$PA/devolucion" "$B"

echo '--- Informe ---'
t 200 'VARIANTE informe publico sin token' GET /api/informes/mas-prestados

pide PUT "/api/prestamos/$PB/devolucion" "$B"
echo "Resultado: $OK correctas, $KO fallidas"
[ "$KO" = 0 ]
