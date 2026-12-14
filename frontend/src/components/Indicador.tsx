import type { ReactNode } from 'react';

export function Indicador({ rotulo, valor, children }: { rotulo: string; valor: ReactNode; children?: ReactNode }) {
  return (
    <div className="indicador">
      <p>{rotulo}</p>
      <strong>{valor}</strong>
      {children && <small>{children}</small>}
    </div>
  );
}
