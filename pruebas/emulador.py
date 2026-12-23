"""Maneja la app dentro del emulador con las herramientas de Chrome y revisa que todo funcione."""
import json, re, subprocess, time, urllib.request
import websocket

APP = "com.nataliagonza.miscuentas"
n = 0


def adb(*a):
    return subprocess.run(["adb", *a], capture_output=True, text=True).stdout


def foto(nombre):
    global n
    n += 1
    time.sleep(1.5)
    with open(f"capturas/{n:02d}-{nombre}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


class Pagina:
    def __init__(self):
        for _ in range(40):
            try:
                pid = adb("shell", "pidof", APP).strip()
                assert pid
                adb("forward", "tcp:9222", f"localabstract:webview_devtools_remote_{pid}")
                t = json.load(urllib.request.urlopen("http://127.0.0.1:9222/json", timeout=5))[0]
                self.ws = websocket.create_connection(t["webSocketDebuggerUrl"], suppress_origin=True, timeout=30)
                if self.js("document.readyState") == "complete":
                    return
            except Exception as e:
                self.error = e
            time.sleep(2)
        raise SystemExit(f"No pude conectarme a la app: {self.error!r}")

    def js(self, codigo):
        self.ws.send(json.dumps({"id": 1, "method": "Runtime.evaluate", "params": {
            "expression": codigo, "awaitPromise": True, "returnByValue": True, "userGesture": True}}))
        while True:
            r = json.loads(self.ws.recv())
            if r.get("id") == 1:
                assert "exceptionDetails" not in r["result"], r["result"]
                return r["result"]["result"].get("value")

    def tocar(self, texto):
        self.js("(()=>{const e=[...document.querySelectorAll('button')].filter(b=>b.textContent.includes(%s)||b.ariaLabel===%s)"
                ";const d=document.querySelector('#d');const x=d.open?e.find(b=>d.contains(b)):e[0];if(!x)throw Error('no está '+%s);x.click()})()"
                % ((json.dumps(texto),) * 3))
        time.sleep(.6)

    def espera(self, condicion):
        for _ in range(40):
            if self.js(condicion):
                return
            time.sleep(.5)
        raise SystemExit("No se cumplió: " + condicion)


def abrir():
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
    return Pagina()


def ok(que, cond):
    print(("OK    " if cond else "FALLA ") + que, flush=True)
    assert cond, que


p = abrir()
foto("bienvenida")
ok("contexto seguro para cifrar", p.js("isSecureContext && !!crypto.subtle"))
ok("sin cartel de instalar", not p.js("document.querySelector('#ins').innerHTML"))
p.tocar("Ver un ejemplo")
foto("inicio")
ok("cargan los logos", p.js("[...document.images].length>0 && [...document.images].every(i=>i.naturalWidth>0)"))
ok("sin internet", p.js("fetch('https://example.com').then(r=>r.status===404,()=>true)"))

# Los datos sobreviven a un cierre forzado
adb("shell", "am", "force-stop", APP)
p = abrir()
ok("conserva los datos al cerrar", p.js("document.querySelector('h1').textContent") == "Hola, Ana")

# Avisos: pide permiso y programa las alarmas
p.tocar("Ajustes")
p.tocar("Avisos de vencimiento")
time.sleep(2)
foto("permiso")
adb("shell", "uiautomator", "dump", "/sdcard/v.xml")
m = re.search(r'permission_allow_button"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', adb("shell", "cat", "/sdcard/v.xml"))
ok("pide permiso para avisar", bool(m))
x1, y1, x2, y2 = map(int, m.groups())
adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
p.espera("document.querySelector('#v').textContent.includes('Activados')")
foto("ajustes")
ok("programa los avisos", APP in adb("shell", "dumpsys", "alarm"))
t = int(adb("shell", "date", "+%s000").strip()) + 15000
p.js("Nativo.programar(JSON.stringify([{t:%d,x:'Banco Nación vence mañana'}]))" % t)
adb("shell", "input", "keyevent", "KEYCODE_HOME")
for _ in range(20):
    time.sleep(6)
    if "vence mañana" in adb("shell", "dumpsys", "notification", "--noredact"):
        break
else:
    ok("llega el aviso", False)
ok("llega el aviso", True)
adb("shell", "cmd", "statusbar", "expand-notifications")
foto("aviso")
adb("shell", "cmd", "statusbar", "collapse")

# Copia de seguridad en Descargas
p = abrir()
p.tocar("Guardar copia")
p.tocar("Descargar archivo")
time.sleep(1)
lista = adb("shell", "ls", "/sdcard/Download")
ok("guarda la copia en Descargas", "mis-cuentas-" in lista)
nombre = re.search(r"mis-cuentas-\S+", lista)[0]
ok("la copia se puede leer", json.loads(adb("shell", "cat", f"/sdcard/Download/{nombre}"))["name"] == "Ana")

# PIN: el archivo queda cifrado
p.tocar("PIN de acceso")
p.js("document.querySelector('#f-p1').value=document.querySelector('#f-p2').value='4821'")
p.tocar("Activar")
p.espera("!document.querySelector('#d').open")
time.sleep(1)
crudo = adb("shell", "run-as", APP, "cat", "files/datos.json")
ok("con PIN queda cifrado", crudo.startswith('{"enc"') and "Heladera" not in crudo)
adb("shell", "am", "force-stop", APP)
p = abrir()
foto("pin")
p.js("document.querySelector('#f-pin').value='4821';document.querySelector('#lk button').click()")
p.espera("!!document.querySelector('.hero')")
ok("entra con el PIN", True)

# Botón atrás
p.tocar("Gastos")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
time.sleep(1)
ok("atrás vuelve a Inicio", p.js("document.querySelector('nav [aria-current]').textContent") == "Inicio")
p.tocar("Nuevo movimiento")
foto("nuevo")
adb("shell", "input", "keyevent", "KEYCODE_BACK")
time.sleep(1)
ok("atrás cierra la ventana", not p.js("document.querySelector('#d').open"))
adb("shell", "input", "keyevent", "KEYCODE_HOME")
print("Todo bien")
