if (new URLSearchParams(location.search).has('shots')) {
	const style = document.createElement('style');
	style.textContent = `:where([data-shot]){position:relative}
[data-shot]{outline:3px dashed #ffde3b;outline-offset:-3px}
[data-shot]::after{content:"Picture " attr(data-shot);position:absolute;z-index:50;top:12px;left:12px;padding:8px 12px;border-radius:6px;background:#ffde3b;color:#14171b;font:700 14px/1 system-ui,sans-serif}
figure.slot{display:block;min-height:260px;background:#cfe5f8}`;
	document.head.append(style);
}
