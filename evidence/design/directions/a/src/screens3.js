// Registry of the later screens (kept apart so screens.js stays readable).
'use strict';
function more() {
  const S2 = require('./screens2');
  return [
    { name: '09-light-sheet', html: S2.lightSheet() },
    { name: '10-sheet-climate', html: S2.climateSheet() },
    { name: '10-sheet-cover', html: S2.coverSheet() },
    { name: '10-sheet-media', html: S2.mediaSheet() },
    { name: '11-edit-home', html: S2.editHome() },
    { name: '12-edit-room', html: S2.editRoom() },
    { name: '12-edit-room-backdrop-accent', html: S2.editBackdrop() },
    { name: '12-edit-card-name-icon-image', html: S2.editCard() },
    { name: '13-add-card', html: S2.addCard() },
    ...require('./screens4').more(),
  ];
}
module.exports = { more };
