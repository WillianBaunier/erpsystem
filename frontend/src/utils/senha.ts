export const DICA_SENHA = 'De 8 a 128 caracteres, com ao menos uma letra e um número.';

/** Mesmos requisitos da API, para avisar antes do envio. A API continua sendo quem decide. */
export function validarSenha(senha: string, login = ''): string | undefined {
  if (senha.length < 8 || senha.length > 128) {
    return 'A senha deve ter entre 8 e 128 caracteres';
  }
  if (!/\p{L}/u.test(senha) || !/\p{Nd}/u.test(senha)) {
    return 'A senha deve ter ao menos uma letra e um número';
  }
  return login && senha.toLowerCase().includes(login.toLowerCase()) ? 'A senha não pode conter o login' : undefined;
}
