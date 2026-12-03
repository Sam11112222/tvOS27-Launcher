package com.tvos27.launcher.web

import com.tvos27.launcher.data.PosterRepository
import fi.iki.elonen.NanoHTTPD
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

class PosterWebServer(
    private val posterRepository: PosterRepository,
    private val onPostersChanged: () -> Unit,
    port: Int = 8088
) : NanoHTTPD(port) {

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method

        return when {
            uri == "/" && method == Method.GET -> {
                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", buildUploadHtml())
            }
            uri == "/api/posters" && method == Method.GET -> {
                val activeId = posterRepository.getActivePosterId()
                val arr = JSONArray()
                posterRepository.loadAllPosters().forEach { p ->
                    arr.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("title", p.titleZh.ifBlank { p.title })
                            put("subtitle", p.subtitleZh.ifBlank { p.subtitle })
                            put("isBuiltIn", p.isBuiltIn)
                            put("isActive", p.id == activeId)
                        }
                    )
                }
                newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", arr.toString())
            }
            uri == "/api/image" && method == Method.GET -> {
                val id = session.parms["id"]
                val poster = posterRepository.loadAllPosters().firstOrNull { it.id == id }
                    ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
                val bytes = posterRepository.getPosterJpegBytes(poster)
                    ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "No image")
                newFixedLengthResponse(
                    Response.Status.OK,
                    "image/jpeg",
                    ByteArrayInputStream(bytes),
                    bytes.size.toLong()
                )
            }
            uri == "/api/upload" && method == Method.POST -> {
                val files = HashMap<String, String>()
                try {
                    session.parseBody(files)
                } catch (e: Exception) {
                    return newFixedLengthResponse(
                        Response.Status.BAD_REQUEST,
                        "application/json",
                        JSONObject().put("error", e.message ?: "Parse failed").toString()
                    )
                }
                val title = session.parms["title"]
                val subtitle = session.parms["subtitle"]
                var uploadedCount = 0
                files.values.forEach { tmpPath ->
                    val tmpFile = File(tmpPath)
                    if (tmpFile.exists()) {
                        val added = posterRepository.addPosterFromFile(tmpFile, title, subtitle)
                        if (added != null) uploadedCount++
                    }
                }
                if (uploadedCount > 0) {
                    onPostersChanged()
                    newFixedLengthResponse(
                        Response.Status.OK,
                        "application/json",
                        JSONObject().put("ok", true).put("count", uploadedCount).toString()
                    )
                } else {
                    newFixedLengthResponse(
                        Response.Status.BAD_REQUEST,
                        "application/json",
                        JSONObject().put("ok", false).put("error", "No valid image uploaded").toString()
                    )
                }
            }
            uri == "/api/activate" && method == Method.POST -> {
                val body = HashMap<String, String>()
                runCatching { session.parseBody(body) }
                val id = session.parms["id"]
                if (!id.isNullOrBlank()) {
                    posterRepository.setActivePosterId(id)
                    onPostersChanged()
                    newFixedLengthResponse(Response.Status.OK, "application/json", """{"ok":true}""")
                } else {
                    newFixedLengthResponse(Response.Status.BAD_REQUEST, "application/json", """{"ok":false}""")
                }
            }
            uri == "/api/delete" && method == Method.POST -> {
                val body = HashMap<String, String>()
                runCatching { session.parseBody(body) }
                val id = session.parms["id"]
                val deleted = if (!id.isNullOrBlank()) posterRepository.deleteCustomPoster(id) else false
                if (deleted) onPostersChanged()
                newFixedLengthResponse(
                    Response.Status.OK,
                    "application/json",
                    JSONObject().put("ok", deleted).toString()
                )
            }
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
        }
    }

    private fun buildUploadHtml(): String = """
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>tvOS 27 海报上传中心</title>
<style>
  :root { color-scheme: dark; }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "PingFang SC", "Microsoft YaHei", sans-serif;
    background: radial-gradient(circle at 20% 10%, #1d4ed8 0%, #070b14 55%, #02040a 100%);
    color: #f8fafc;
    min-height: 100vh;
    padding: 28px 18px 60px;
  }
  .container { max-width: 880px; margin: 0 auto; }
  .glass {
    background: rgba(18, 28, 48, 0.52);
    backdrop-filter: blur(24px);
    -webkit-backdrop-filter: blur(24px);
    border: 1px solid rgba(255, 255, 255, 0.22);
    box-shadow: 0 24px 60px rgba(0, 0, 0, 0.45), inset 0 1px 0 rgba(255, 255, 255, 0.35);
    border-radius: 28px;
    padding: 24px;
    margin-bottom: 22px;
  }
  h1 { margin: 0 0 6px; font-size: 26px; font-weight: 700; }
  .sub { margin: 0; color: #cbd5e1; font-size: 14px; }
  .row { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; margin-top: 16px; }
  @media (max-width: 640px) { .row { grid-template-columns: 1fr; } }
  input[type="text"] {
    width: 100%;
    padding: 12px 16px;
    border-radius: 14px;
    border: 1px solid rgba(255,255,255,0.22);
    background: rgba(255,255,255,0.08);
    color: #fff;
    font-size: 15px;
    outline: none;
  }
  .dropzone {
    margin-top: 14px;
    border: 1.5px dashed rgba(125, 211, 252, 0.65);
    border-radius: 20px;
    padding: 32px 16px;
    text-align: center;
    background: rgba(56, 189, 248, 0.08);
    cursor: pointer;
    transition: 0.2s;
  }
  .dropzone:hover { background: rgba(56, 189, 248, 0.16); }
  .btn {
    display: inline-block;
    margin-top: 16px;
    padding: 12px 24px;
    border-radius: 999px;
    border: 1px solid rgba(255,255,255,0.4);
    background: linear-gradient(135deg, #38bdf8, #2563eb);
    color: #fff;
    font-weight: 600;
    font-size: 15px;
    cursor: pointer;
  }
  .btn-sm {
    padding: 7px 14px;
    font-size: 13px;
    margin-top: 0;
  }
  .btn-danger { background: rgba(239, 68, 68, 0.78); }
  .btn-ghost { background: rgba(255, 255, 255, 0.12); }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
    gap: 16px;
    margin-top: 16px;
  }
  .card {
    border-radius: 20px;
    overflow: hidden;
    background: rgba(15, 23, 42, 0.78);
    border: 1px solid rgba(255, 255, 255, 0.18);
  }
  .card img { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; display: block; }
  .card-body { padding: 12px 14px; }
  .card-title { font-weight: 600; font-size: 15px; margin-bottom: 4px; }
  .card-sub { color: #94a3b8; font-size: 12px; margin-bottom: 10px; }
  .actions { display: flex; gap: 8px; flex-wrap: wrap; }
  .badge { font-size: 11px; padding: 3px 9px; border-radius: 999px; background: rgba(56, 189, 248, 0.25); color: #7dd3fc; }
  #status { margin-top: 12px; font-size: 14px; color: #7dd3fc; }
</style>
</head>
<body>
  <div class="container">
    <div class="glass">
      <h1>tvOS 27 海报上传中心</h1>
      <p class="sub">上传 16:9 高清海报图片，电视桌面 Top Shelf 将实时更新（Poster Upload Center）</p>

      <div class="row">
        <input id="titleInput" type="text" placeholder="海报标题（可选，例如：星际穿越）" />
        <input id="subtitleInput" type="text" placeholder="副标题（可选，例如：4K 杜比视界）" />
      </div>

      <label class="dropzone" id="dropzone">
        <div style="font-size:16px;font-weight:600;">点击选择图片 或 拖拽照片到此处</div>
        <div style="font-size:13px;color:#cbd5e1;margin-top:6px;">支持 JPG / PNG / WebP（推荐 1920×1080 横屏海报）</div>
        <input id="fileInput" type="file" accept="image/*" multiple style="display:none" />
      </label>

      <div id="fileList" style="margin-top:10px;font-size:13px;color:#cbd5e1;"></div>
      <button class="btn" onclick="uploadFiles()">上传并设为电视封面</button>
      <div id="status"></div>
    </div>

    <div class="glass">
      <h2 style="margin:0;font-size:19px;">当前桌面海报库</h2>
      <div class="grid" id="posterGrid"></div>
    </div>
  </div>

<script>
const fileInput = document.getElementById('fileInput');
const dropzone = document.getElementById('dropzone');
let selectedFiles = [];

fileInput.addEventListener('change', (e) => {
  selectedFiles = Array.from(e.target.files || []);
  renderSelected();
});

dropzone.addEventListener('dragover', (e) => { e.preventDefault(); });
dropzone.addEventListener('drop', (e) => {
  e.preventDefault();
  selectedFiles = Array.from(e.dataTransfer.files || []);
  renderSelected();
});

function renderSelected() {
  const el = document.getElementById('fileList');
  el.textContent = selectedFiles.length ? ('已选择 ' + selectedFiles.length + ' 张图片：' + selectedFiles.map(f => f.name).join(', ')) : '';
}

async function uploadFiles() {
  if (!selectedFiles.length) {
    document.getElementById('status').textContent = '请先选择至少一张图片';
    return;
  }
  const fd = new FormData();
  fd.append('title', document.getElementById('titleInput').value);
  fd.append('subtitle', document.getElementById('subtitleInput').value);
  selectedFiles.forEach((f, idx) => fd.append('file' + idx, f));
  document.getElementById('status').textContent = '正在上传到电视…';
  const res = await fetch('/api/upload', { method: 'POST', body: fd });
  const data = await res.json();
  if (data.ok) {
    document.getElementById('status').textContent = '上传成功！电视封面已实时更新。';
    selectedFiles = [];
    fileInput.value = '';
    renderSelected();
    loadPosters();
  } else {
    document.getElementById('status').textContent = '上传失败：' + (data.error || '未知错误');
  }
}

async function activatePoster(id) {
  await fetch('/api/activate?id=' + encodeURIComponent(id), { method: 'POST' });
  loadPosters();
}

async function deletePoster(id) {
  await fetch('/api/delete?id=' + encodeURIComponent(id), { method: 'POST' });
  loadPosters();
}

async function loadPosters() {
  const res = await fetch('/api/posters');
  const posters = await res.json();
  const grid = document.getElementById('posterGrid');
  grid.innerHTML = posters.map(p => `
    <div class="card">
      <img src="/api/image?id=${'$'}{encodeURIComponent(p.id)}" loading="lazy" />
      <div class="card-body">
        <div class="card-title">${'$'}{p.title} ${'$'}{p.isActive ? '<span class="badge">当前封面</span>' : ''}</div>
        <div class="card-sub">${'$'}{p.subtitle}</div>
        <div class="actions">
          <button class="btn btn-sm btn-ghost" onclick="activatePoster('${'$'}{p.id}')">设为封面</button>
          ${'$'}{p.isBuiltIn ? '' : `<button class="btn btn-sm btn-danger" onclick="deletePoster('${'$'}{p.id}')">删除</button>`}
        </div>
      </div>
    </div>
  `).join('');
}

loadPosters();
</script>
</body>
</html>
    """.trimIndent()

    companion object {
        fun getLocalIpv4Addresses(): List<String> {
            val result = mutableListOf<String>()
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            addr.hostAddress?.let { result.add(it) }
                        }
                    }
                }
            }
            return result.distinct()
        }
    }
}
