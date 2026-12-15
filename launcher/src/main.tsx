import { useState } from 'react';
import { createRoot } from 'react-dom/client';
import { invoke } from '@tauri-apps/api/core';
import './style.css';

function App() {
  const [status, setStatus] = useState('');
  const run = (cmd: string, ok: string) => async () => {
    setStatus('');
    try { await invoke(cmd); setStatus(ok); } catch (e) { setStatus(String(e)); }
  };
  return (
    <main>
      <div className="card">
        <h1>VIBE<span>CLIENT</span></h1>
        <p className="tag">YOUR GAME. YOUR VIBE.</p>
        <button className="play" onClick={run('play', 'Opening Minecraft Launcher. Pick VIBECLIENT and press Play.')}>PLAY</button>
        <p className="ver">Minecraft 1.21.1 · Fabric</p>
        <div className="row">
          <button onClick={run('open_mods', '')}>Mods folder</button>
          <button onClick={run('open_logs', '')}>Logs folder</button>
        </div>
        <p className="status">{status}</p>
      </div>
      <footer>In game, press Right Shift for the mod menu</footer>
    </main>
  );
}
createRoot(document.getElementById('root')!).render(<App />);
