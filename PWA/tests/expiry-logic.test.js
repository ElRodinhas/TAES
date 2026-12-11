const { test, describe } = require('node:test');
const assert = require('node:assert/strict');

function calcularDiasParaExpirar(dataValidade) {
    if (!dataValidade) return null;
    
    const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dataValidade);
    if (!partes) return null;
    
    const [, ano, mes, dia] = partes.map(Number);
    const validade = new Date(Date.UTC(ano, mes - 1, dia));
    
    if (validade.getUTCFullYear() !== ano || validade.getUTCMonth() !== mes - 1 ||
        validade.getUTCDate() !== dia) return null;

    const hoje = new Date();
    const inicioHoje = Date.UTC(hoje.getFullYear(), hoje.getMonth(), hoje.getDate());
    
    return (validade.getTime() - inicioHoje) / (1000 * 60 * 60 * 24);
}

function obterEstadoValidade(dataValidade, limiteDias = 3) {
    const dias = calcularDiasParaExpirar(dataValidade);
    if (dias === null) return null;
    if (dias < 0) return 'expirado';
    if (dias <= limiteDias) return 'quase';
    return null;
}

describe('SCRUM-63: Expiry Date Logic', () => {

    test('Deve retornar "expirado" para datas no passado', () => {
        // Data fixa no passado
        assert.equal(obterEstadoValidade('2020-01-01'), 'expirado');
    });

    test('Deve retornar "quase" para a data de hoje e amanhã', () => {
        const hoje = new Date();
        const hojeStr = hoje.toISOString().split('T')[0];
        
        const amanha = new Date();
        amanha.setDate(amanha.getDate() + 1);
        const amanhaStr = amanha.toISOString().split('T')[0];

        assert.equal(obterEstadoValidade(hojeStr), 'quase');
        assert.equal(obterEstadoValidade(amanhaStr), 'quase');
    });

    test('Deve retornar "null" (normal) para datas distantes', () => {
        const daquiA10Dias = new Date();
        daquiA10Dias.setDate(daquiA10Dias.getDate() + 10);
        const dataStr = daquiA10Dias.toISOString().split('T')[0];
        
        assert.equal(obterEstadoValidade(dataStr), null);
    });

    test('Deve retornar "null" para datas inválidas, vazias ou nulas', () => {
        assert.equal(obterEstadoValidade(null), null);
        assert.equal(obterEstadoValidade(''), null);
        assert.equal(obterEstadoValidade('data-invalida'), null);
        assert.equal(obterEstadoValidade('2026-02-30'), null); // Data impossível
    });
});