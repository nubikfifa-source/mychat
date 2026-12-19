import os
from fastapi import FastAPI, Request
from fastapi.responses import FileResponse, JSONResponse
from llama_cpp import Llama
from huggingface_hub import hf_hub_download

app = FastAPI()

from fastapi.middleware.cors import CORSMiddleware

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)
def find_file(name):
    for p in [f"static/{name}", name]:
        if os.path.isfile(p):
            return p
    return None

INDEX_PATH = find_file("index.html")
DEV_AUTH_PATH = find_file("dev_auth.js")
print(f"[MyChat] index.html: {INDEX_PATH}", flush=True)

# ==== МОДЕЛЬ ====
# Если модель своя — загрузи её на HuggingFace и укажи репо/файл здесь,
# либо положи .gguf прямо в репозиторий и укажи локальный путь.
MODEL_REPO = os.environ.get("MODEL_REPO", "Qwen/Qwen2.5-0.5B-Instruct-GGUF")
MODEL_FILE = os.environ.get("MODEL_FILE", "qwen2.5-0.5b-instruct-q4_k_m.gguf")

model_path = os.environ.get("MODEL_PATH")
if not model_path:
    print(f"[AI] Скачиваем {MODEL_REPO}/{MODEL_FILE}...", flush=True)
    model_path = hf_hub_download(repo_id=MODEL_REPO, filename=MODEL_FILE)

print("[AI] Загружаем модель...", flush=True)
llm = Llama(model_path=model_path, n_ctx=2048, n_threads=2)
print("[AI] Готово", flush=True)

@app.post("/api/ai")
async def ai(request: Request):
    data = await request.json()
    prompt = data.get("prompt", "").strip()
    if not prompt:
        return {"reply": "Пустой запрос."}
    try:
        r = llm.create_chat_completion(
            messages=[{"role": "user", "content": prompt}],
            max_tokens=256,
            temperature=0.7,
        )
        return {"reply": r["choices"][0]["message"]["content"]}
    except Exception as e:
        return JSONResponse({"reply": f"Ошибка: {e}"}, status_code=200)

@app.get("/")
async def root():
    if not INDEX_PATH:
        return JSONResponse({"error": "index.html not found", "files": os.listdir(".")}, status_code=404)
    return FileResponse(INDEX_PATH)

@app.get("/dev_auth.js")
async def dev_auth():
    if not DEV_AUTH_PATH:
        return JSONResponse({"error": "dev_auth.js not found"}, status_code=404)
    return FileResponse(DEV_AUTH_PATH)
