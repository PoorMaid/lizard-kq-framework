import { App } from './app.js';
import { bootApp } from './kit/boot.js';

var app = new App();
window.__app = app;

bootApp(function () { return app.init(); });
