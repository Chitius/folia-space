#!/usr/bin/env node
// Zero-dependency Wi-Fi LAN bridge for PC Folia Desktop:
// Exposes 0.0.0.0:32117 on your local network and forwards:
//   - /v1/lyric        -> http://127.0.0.1:32109/v1/lyric (Desktop Lyric API)
//   - /stage/* & WS    -> http://127.0.0.1:32107/stage/*  (Desktop Stage API + WebSocket)
// Usage: node tools/folia-lan-bridge.mjs [listenPort=32117] [stagePort=32107] [lyricPort=32109]

import http from 'node:http';
import net from 'node:net';
import os from 'node:os';

const listenPort = Number(process.argv[2] || 32117);
const stagePort = Number(process.argv[3] || 32107);
const lyricPort = Number(process.argv[4] || 32109);
const targetHost = '127.0.0.1';

const server = http.createServer((req, res) => {
  const urlPath = (req.url || '/').split('?')[0];
  const upstreamPort = urlPath === '/v1/lyric' ? lyricPort : stagePort;

  const headers = { ...req.headers, host: `${targetHost}:${upstreamPort}` };
  const proxyReq = http.request(
    {
      hostname: targetHost,
      port: upstreamPort,
      path: req.url,
      method: req.method,
      headers,
    },
    (proxyRes) => {
      res.writeHead(proxyRes.statusCode || 502, proxyRes.headers);
      proxyRes.pipe(res);
    },
  );

  proxyReq.on('error', (err) => {
    if (!res.headersSent) {
      res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
    }
    res.end(
      JSON.stringify({
        error: `Upstream ${targetHost}:${upstreamPort} unreachable`,
        detail: err.message,
      }),
    );
  });

  req.pipe(proxyReq);
});

server.on('upgrade', (req, clientSocket, head) => {
  const upstreamSocket = net.connect(stagePort, targetHost, () => {
    let rawHeaders = `${req.method} ${req.url} HTTP/${req.httpVersion}\r\n`;
    for (let i = 0; i < req.rawHeaders.length; i += 2) {
      const name = req.rawHeaders[i];
      const value = name.toLowerCase() === 'host' ? `${targetHost}:${stagePort}` : req.rawHeaders[i + 1];
      rawHeaders += `${name}: ${value}\r\n`;
    }
    rawHeaders += '\r\n';
    upstreamSocket.write(rawHeaders);
    if (head && head.length > 0) {
      upstreamSocket.write(head);
    }
    clientSocket.pipe(upstreamSocket);
    upstreamSocket.pipe(clientSocket);
  });

  upstreamSocket.on('error', () => {
    clientSocket.destroy();
  });
  clientSocket.on('error', () => {
    upstreamSocket.destroy();
  });
});

server.listen(listenPort, '0.0.0.0', () => {
  console.log(`[Folia LAN Bridge] Listening on http://0.0.0.0:${listenPort}`);
  console.log(`  - /stage/* & WS  -> http://${targetHost}:${stagePort}`);
  console.log(`  - /v1/lyric      -> http://${targetHost}:${lyricPort}`);
  const nets = os.networkInterfaces();
  for (const [name, addrs] of Object.entries(nets)) {
    for (const addr of addrs || []) {
      if (addr.family === 'IPv4' && !addr.internal) {
        console.log(`  -> Headset URL (${name}): http://${addr.address}:${listenPort}`);
      }
    }
  }
});
