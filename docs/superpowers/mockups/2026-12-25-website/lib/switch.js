{
const names = ['Key art', 'Block by block', 'Realm map', 'Living town'];
const here = Number(document.documentElement.dataset.concept);
const host = document.createElement('div');
const root = host.attachShadow({ mode: 'open' });
root.innerHTML = `<style>
:host{position:fixed;z-index:999;left:12px;bottom:12px;font:500 13px/1 system-ui,sans-serif}
nav{display:flex;gap:2px;padding:4px;border-radius:10px;background:#111a;background:#14171b;color:#fff;box-shadow:0 6px 20px #0004}
a,button{all:unset;box-sizing:border-box;cursor:pointer;min-width:34px;height:34px;padding:0 10px;display:grid;place-items:center;border-radius:7px;color:#cfd5db}
a:hover,button:hover{background:#2b3138;color:#fff}
a:focus-visible,button:focus-visible{outline:2px solid #7cc4ff}
[aria-current],[aria-pressed=true]{background:#fff;color:#14171b}
</style><nav aria-label="Concept switcher">${names.map((n, i) => `<a href="${i + 1}.html" title="${n}" ${i + 1 === here ? 'aria-current="page"' : ''}>${i + 1}</a>`).join('')}<button aria-pressed="false">Picture list</button></nav>`;
document.body.append(host);
const style = document.createElement('style');
style.textContent = `:where([data-shot]){position:relative}
.show-shots [data-shot]::after{content:"Picture " attr(data-shot);position:absolute;z-index:50;top:12px;left:12px;padding:8px 12px;border-radius:6px;background:#ffde3b;color:#14171b;font:700 14px/1 system-ui,sans-serif}
.show-shots [data-shot]{outline:3px dashed #ffde3b;outline-offset:-3px}`;
document.head.append(style);
const toggle = root.querySelector('button');
toggle.onclick = () => toggle.setAttribute('aria-pressed', document.documentElement.classList.toggle('show-shots'));
}
