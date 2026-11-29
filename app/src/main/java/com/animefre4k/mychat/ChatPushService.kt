package com.animefre4k.mychat

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Base64
import androidx.core.app.NotificationCompat
import okhttp3.*
import okio.ByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class ChatPushService : Service() {

    private var ws: WebSocket? = null
    private val client = OkHttpClient.Builder().pingInterval(25, TimeUnit.SECONDS).build()

    companion object {
        var isAppForeground = false
        var currentUser = ""
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNotif()
        connectMqttWs()
        return START_STICKY
    }

    private fun startForegroundNotif() {
        val ch = "mychat_bg"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(ch, "MyChat Фоновая служба", NotificationManager.IMPORTANCE_MIN)
            )
        }
        val n = NotificationCompat.Builder(this, ch)
            .setContentTitle("MyChat")
            .setContentText("Ожидание новых сообщений...")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, n)
        }
    }

    private fun connectMqttWs() {
        ws?.cancel()
        val req = Request.Builder()
            .url("wss://broker.emqx.io:8084/mqtt")
            .addHeader("Sec-WebSocket-Protocol", "mqtt")
            .build()

        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val cid = "mc_and_" + System.currentTimeMillis()
                webSocket.send(buildMqttConnect(cid))
                webSocket.send(buildMqttSubscribe("mychat/tg/v3/+"))
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                try {
                    val raw = bytes.utf8()
                    val idx = raw.indexOf("mychat/tg/v3/")
                    if (idx != -1) {
                        val afterTopic = raw.substring(idx)
                        val b64Start = afterTopic.indexOfFirst { it == 'e' && afterTopic.substring(afterTopic.indexOf(it)).startsWith("eyJ") }
                        if (b64Start != -1) {
                            val b64 = afterTopic.substring(b64Start).trim()
                            val jsonStr = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
                            val obj = JSONObject(jsonStr)
                            val sender = obj.optString("user", "")
                            val text = obj.optString("text", "")
                            if (!isAppForeground && sender.isNotEmpty() && sender != currentUser && text.isNotEmpty()) {
                                showPush(sender, text)
                            }
                        }
                    }
                } catch (_: Throwable) {}
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Thread.sleep(4000)
                connectMqttWs()
            }
        })
    }

    private fun showPush(sender: String, text: String) {
        val ch = "mychat_msg"
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(ch, "Сообщения MyChat", NotificationManager.IMPORTANCE_HIGH))
        }
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, ch)
            .setContentTitle(sender)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify((System.currentTimeMillis() % 10000).toInt(), n)
    }

    private fun buildMqttConnect(clientId: String): ByteString {
        val out = ByteArrayOutputStream()
        val payload = ByteArrayOutputStream()
        payload.write(0x00); payload.write(0x04); payload.write("MQTT".toByteArray())
        payload.write(0x04); payload.write(0x02); payload.write(0x00); payload.write(0x3C)
        val idBytes = clientId.toByteArray()
        payload.write(idBytes.size shr 8); payload.write(idBytes.size and 0xFF); payload.write(idBytes)
        out.write(0x10); out.write(payload.size()); out.write(payload.toByteArray())
        return ByteString.of(*out.toByteArray())
    }

    private fun buildMqttSubscribe(topic: String): ByteString {
        val out = ByteArrayOutputStream()
        val payload = ByteArrayOutputStream()
        payload.write(0x00); payload.write(0x01)
        val tBytes = topic.toByteArray()
        payload.write(tBytes.size shr 8); payload.write(tBytes.size and 0xFF); payload.write(tBytes)
        payload.write(0x00)
        out.write(0x82); out.write(payload.size()); out.write(payload.toByteArray())
        return ByteString.of(*out.toByteArray())
    }
}
