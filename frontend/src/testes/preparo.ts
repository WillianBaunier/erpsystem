import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';

// o jsdom nao implementa o dialogo nativo nem a rolagem
HTMLDialogElement.prototype.showModal = function abrir() {
  this.open = true;
};
HTMLDialogElement.prototype.close = function fechar() {
  this.open = false;
};
window.scrollTo = () => undefined;

afterEach(() => {
  cleanup();
  sessionStorage.clear();
});
