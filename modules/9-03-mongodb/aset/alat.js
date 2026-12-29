// Alat bantu lab: ringkas(kursor) menampilkan inti dari explain("executionStats").
function ringkas(kursor) {
  const e = kursor.explain('executionStats');
  const tahap = JSON.stringify(e.queryPlanner.winningPlan).match(/"stage":"[A-Z_]+"/g).map(x => x.slice(9, -1)).join(' > ');
  const s = e.executionStats;
  return `${tahap} | dikembalikan=${s.nReturned} kunci=${s.totalKeysExamined} dokumen=${s.totalDocsExamined} ms=${s.executionTimeMillis}`;
}
