import os
import secrets
import requests
from fastapi import FastAPI, Request, Header
from fastapi.responses import FileResponse, JSONResponse
from fastapi.middleware.cors import CORSMiddleware
import uvicorn

app = FastAPI()

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

def find_file(name: str):
    for p in [f"static/{name}", name]:
        if os.path.isfile(p):
            return p
    return None

INDEX_PATH = find_file("index.html")
DEV_AUTH_PATH = find_file("dev_auth.js")

# Секретные ключи берём строго из переменных окружения Railway (Variables)
DEV_SECRET = os.environ.get("DEV_SECRET", "mychat_super_secret_2026")
AI_API_KEY = os.environ.get("AI_API_KEY", "")
AI_API_URL = os.environ.get("AI_API_URL", "https://openrouter.ai")
AI_MODEL = os.environ.get("AI_MODEL", "meta-llama/llama-3.3-70b-instruct:free")

# Активные сессии разработчиков в памяти сервера
ACTIVE_DEV_TOKENS = set()

print(f"[MyChat] Сервер инициализирован. index.html: {INDEX_PATH}", flush=True)


@app.get("/health")
async def health():
    return {"status": "ok", "service": "MyChat Railway"}


@app.post("/api/dev/login")
async def dev_login(request: Request):
    data = await request.json()
    password = str(data.get("password", "")).strip()
    if secrets.compare_digest(password, DEV_SECRET):
        token = secrets.token_hex(32)
        ACTIVE_DEV_TOKENS.add(token)
        return {"ok": True, "token": token, "role": "DEV"}
    return JSONResponse({"ok": False, "error": "Неверный ключ разработчика"}, status_code=403)


@app.post("/api/dev/verify")
async def dev_verify(authorization: str = Header(default="")):
    token = authorization.replace("Bearer ", "").strip()
    if token and token in ACTIVE_DEV_TOKENS:
        return {"ok": True, "role": "DEV"}
    return JSONResponse({"ok": False, "error": "Сессия недействительна"}, status_code=401)


@app.post("/api/ai")
async def ai(request: Request):
    data = await request.json()
    prompt = str(data.get("prompt", "")).strip()
    if not prompt:
        return {"reply": "Пустой запрос."}

    if not AI_API_KEY:
        return {
            "reply": "ИИ-модуль подключён к серверу, но в настройках Railway (Variables) ещё не добавлен AI_API_KEY."
        }

    try:
        headers = {
            "Authorization": f"Bearer {AI_API_KEY}",
            "Content-Type": "application/json",
        }
        payload = {
            "model": AI_MODEL,
            "messages": [
                {
                    "role": "system",
                    "content": "Ты встроенный ИИ-помощник мессенджера MyChat. Отвечай кратко, по делу и дружелюбно на русском языке.",
                },
                {"role": "user", "content": prompt},
            ],
            "max_tokens": 512,
            "temperature": 0.7,
        }
        resp = requests.post(AI_API_URL, headers=headers, json=payload, timeout=20)
        resp_data = resp.json()

        if "choices" in resp_data and len(resp_data["choices"]) > 0:
            reply_text = resp_data["choices"][0]["message"]["content"]
            return {"reply": reply_text}

        return {"reply": f"Ошибка ответа API: {resp_data}"}
    except Exception as e:
        return JSONResponse({"reply": f"Ошибка соединения с ИИ: {e}"}, status_code=200)


@app.get("/")
async def root():
    if not INDEX_PATH:
        return JSONResponse(
            {"error": "index.html not found", "files": os.listdir(".")},
            status_code=404,
        )
    return FileResponse(INDEX_PATH)


@app.get("/dev_auth.js")
async def dev_auth():
    if not DEV_AUTH_PATH:
        return JSONResponse({"error": "dev_auth.js not found"}, status_code=404)
    return FileResponse(DEV_AUTH_PATH)


if __name__ == "__main__":
    port = int(os.environ.get("PORT", 8080))
    uvicorn.run(app, host="0.0.0.0", port=port)
