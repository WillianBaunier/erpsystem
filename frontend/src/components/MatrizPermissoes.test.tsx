import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { alternar, MatrizPermissoes } from './MatrizPermissoes';

const clientes = { modulo: 'CLIENTES', rotulo: 'Clientes', operacoes: ['VISUALIZAR', 'INCLUIR', 'EDITAR'] };

describe('alternar', () => {
  it('marcar uma alteracao libera tambem a visualizacao', () =>
    expect(alternar([], clientes, 'EDITAR').sort()).toEqual(['CLIENTES:EDITAR', 'CLIENTES:VISUALIZAR']));
  it('desmarcar a visualizacao retira as demais do modulo', () =>
    expect(alternar(['CLIENTES:VISUALIZAR', 'CLIENTES:EDITAR', 'PEDIDOS:EDITAR'], clientes, 'VISUALIZAR')).toEqual(['PEDIDOS:EDITAR']));
  it('nao repete a visualizacao que o perfil ja garante', () =>
    expect(alternar([], clientes, 'EDITAR', ['CLIENTES:VISUALIZAR'])).toEqual(['CLIENTES:EDITAR']));
});

describe('MatrizPermissoes', () => {
  it('so permite conceder o que a propria pessoa possui', async () => {
    const aoMudar = vi.fn();
    render(<MatrizPermissoes catalogo={[clientes]} marcadas={[]} concediveis={['CLIENTES:VISUALIZAR']} aoMudar={aoMudar} />);
    expect(screen.getByRole('checkbox', { name: 'Editar em Clientes' })).toBeDisabled();
    expect(screen.queryByRole('checkbox', { name: 'Excluir em Clientes' })).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('checkbox', { name: 'Visualizar em Clientes' }));
    expect(aoMudar).toHaveBeenCalledWith(['CLIENTES:VISUALIZAR']);
  });
});
