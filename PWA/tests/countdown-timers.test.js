const { test, describe } = require('node:test');
const assert = require('node:assert/strict');

const {
  parseStepDurationSeconds,
  formatTimerSeconds
} = require('../js/recipes/recipe-book.js');

describe('US-17: Built-in countdown timers', () => {
  test('SCRUM-35: Extrai corretamente durações em minutos e segundos do texto do passo', () => {
    assert.equal(parseStepDurationSeconds('Cozer a massa durante 2 minutos.'), 120);
    assert.equal(parseStepDurationSeconds('Escalfar o ovo durante 45 segundos.'), 45);
    assert.equal(parseStepDurationSeconds('Deixar apurar 1 minuto e 30 segundos.'), 90);
    assert.equal(parseStepDurationSeconds('Misturar bem os ingredientes.'), 0);
  });

  test('SCRUM-35: Formata segundos para MM:SS corretamente', () => {
    assert.equal(formatTimerSeconds(120), '02:00');
    assert.equal(formatTimerSeconds(65), '01:05');
    assert.equal(formatTimerSeconds(0), '00:00');
    assert.equal(formatTimerSeconds(-5), '00:00');
  });
});