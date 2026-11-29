window.MyChatDev = {
  DEV_LOGIN: "animefre4k",
  _k: "YXNrbWVvcmRlYWQxMjM0",
  FAV_GAME: "Андертейл",
  SECRET_CODE: "czr1b4m8",
  RIDDLE_ANS: "зачем мне холодильник если я не курю",

  checkPass: function(login, pass) {
    if (!login || !pass) return false;
    return login.trim() === this.DEV_LOGIN && pass.trim() === atob(this._k);
  },

  startChallenge: function(onSuccess) {
    const old = document.getElementById("devVerifyBox");
    if (old) old.remove();

    const wrap = document.createElement("div");
    wrap.id = "devVerifyBox";
    wrap.style.cssText = "position:fixed;inset:0;background:#090B10F2;display:flex;align-items:center;justify-content:center;z-index:200;padding:20px";

    const card = document.createElement("div");
    card.style.cssText = "background:#17212B;border:1px solid #FF4B91;border-radius:18px;padding:22px;width:100%;max-width:360px;color:#fff;text-align:center;box-shadow:0 0 24px #FF4B9133";
    wrap.appendChild(card);
    document.body.appendChild(wrap);

    const norm = s => s.toLowerCase().replace(/[^a-zа-яё0-9\s]/g, "").replace(/\s+/g, " ").trim();

    const renderStep1 = () => {
      card.innerHTML = `<div style="color:#FF4B91;font-weight:800;font-size:13px;margin-bottom:6px">⚡ DEV VERIFICATION • ШАГ 1/3</div>
        <div style="font-size:15px;font-weight:700;margin-bottom:14px">Любимая игра?</div>
        <div id="gBtns" style="display:flex;flex-direction:column;gap:8px"></div>
        <div id="vErr" style="color:#FF4B91;font-size:12px;margin-top:10px"></div>`;
      ["Андертейл", "Дельтарун", "Еартхбаунд"].forEach(g => {
        const b = document.createElement("button");
        b.textContent = g;
        b.style.cssText = "background:#242F3D;border:1px solid #5288C1;color:#fff;padding:10px;border-radius:10px;font-weight:700;cursor:pointer";
        b.onclick = () => {
          if (g === this.FAV_GAME) renderStep2();
          else document.getElementById("vErr").textContent = "Неверная игра! Доступ отклонён.";
        };
        card.querySelector("#gBtns").appendChild(b);
      });
    };

    const renderStep2 = () => {
      card.innerHTML = `<div style="color:#FF4B91;font-weight:800;font-size:13px;margin-bottom:6px">⚡ DEV VERIFICATION • ШАГ 2/3</div>
        <div style="font-size:15px;font-weight:700;margin-bottom:12px">Введите код доступа</div>
        <input id="vCode" placeholder="Код..." style="width:100%;background:#242F3D;border:1px solid #5288C1;color:#00E5FF;padding:10px;border-radius:10px;margin-bottom:10px;text-align:center;font-weight:700">
        <button id="vNext2" style="width:100%;background:#FF4B91;border:none;color:#fff;padding:10px;border-radius:10px;font-weight:700;cursor:pointer">Далее</button>
        <div id="vErr" style="color:#FF4B91;font-size:12px;margin-top:8px"></div>`;
      card.querySelector("#vNext2").onclick = () => {
        const val = card.querySelector("#vCode").value.trim();
        if (val === this.SECRET_CODE) renderStep3();
        else card.querySelector("#vErr").textContent = "Неверный код доступа!";
      };
    };

    const renderStep3 = () => {
      card.innerHTML = `<div style="color:#FF4B91;font-weight:800;font-size:13px;margin-bottom:6px">⚡ DEV VERIFICATION • ШАГ 3/3</div>
        <div style="font-size:13px;line-height:1.4;color:#DCE4EE;margin-bottom:12px">Летят два крокодила: один налево, другой на север. Сколько весит килограмм асфальта, если ёжику 15 лет?</div>
        <input id="vAns" placeholder="Ваш ответ..." style="width:100%;background:#242F3D;border:1px solid #00E676;color:#fff;padding:10px;border-radius:10px;margin-bottom:10px">
        <button id="vDone" style="width:100%;background:#00E676;border:none;color:#000;padding:10px;border-radius:10px;font-weight:800;cursor:pointer">Подтвердить личность DEV</button>
        <div id="vErr" style="color:#FF4B91;font-size:12px;margin-top:8px"></div>`;
      card.querySelector("#vDone").onclick = () => {
        const ans = norm(card.querySelector("#vAns").value);
        if (ans === norm(this.RIDDLE_ANS)) {
          wrap.remove();
          onSuccess();
        } else {
          card.querySelector("#vErr").textContent = "Неверный ответ на контрольную задачу!";
        }
      };
    };

    renderStep1();
  }
};
