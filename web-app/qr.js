/* ==========================================================================
   ZUPPY WEB — Gerador de QR Code ISO/IEC 18004 offline (zero API externa)
   Byte mode, ECC Level L, Versões 1 a 9 (até 230 bytes UTF-8)
   ========================================================================== */

// GF(256) tables with primitive polynomial 0x11D
const EXP = new Uint8Array(512);
const LOG = new Uint8Array(256);
(() => {
  let x = 1;
  for (let i = 0; i < 255; i++) {
    EXP[i] = x;
    LOG[x] = i;
    x <<= 1;
    if (x & 0x100) x ^= 0x11d;
  }
  for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];
})();

function gfMul(a, b) {
  return a === 0 || b === 0 ? 0 : EXP[LOG[a] + LOG[b]];
}

function rsGeneratorPoly(degree) {
  let poly = [1];
  for (let i = 0; i < degree; i++) {
    const next = new Array(poly.length + 1).fill(0);
    for (let j = 0; j < poly.length; j++) {
      next[j] ^= poly[j];
      next[j + 1] ^= gfMul(poly[j], EXP[i]);
    }
    poly = next;
  }
  return poly;
}

function rsComputeEcc(data, ecCount) {
  const gen = rsGeneratorPoly(ecCount);
  const res = new Uint8Array(ecCount);
  for (let i = 0; i < data.length; i++) {
    const factor = data[i] ^ res[0];
    for (let j = 0; j < ecCount - 1; j++) res[j] = res[j + 1];
    res[ecCount - 1] = 0;
    if (factor !== 0) {
      for (let j = 0; j < ecCount; j++) {
        res[j] ^= gfMul(gen[j + 1], factor);
      }
    }
  }
  return res;
}

// ISO/IEC 18004 ECC Level L specs for versions 1..9:
// [totalDataCodewords, ecPerBlock, blocksG1, dataPerG1, blocksG2, dataPerG2]
const VERSION_L = [
  null,
  [19, 7, 1, 19, 0, 0],
  [34, 10, 1, 34, 0, 0],
  [55, 15, 1, 55, 0, 0],
  [80, 20, 1, 80, 0, 0],
  [108, 26, 1, 108, 0, 0],
  [136, 18, 2, 68, 0, 0],
  [156, 20, 2, 78, 0, 0],
  [194, 24, 2, 97, 0, 0],
  [232, 30, 2, 116, 0, 0]
];

const ALIGN_POS = [
  null,
  [],
  [6, 18],
  [6, 22],
  [6, 26],
  [6, 30],
  [6, 34],
  [6, 22, 38],
  [6, 24, 42],
  [6, 26, 46]
];

function selectVersion(byteLen) {
  for (let v = 1; v <= 9; v++) {
    const capBits = VERSION_L[v][0] * 8;
    const neededBits = 4 + 8 + byteLen * 8;
    if (neededBits <= capBits) return v;
  }
  return 9;
}

function encodeCodewords(bytes, version) {
  const [totalData, ecPerBlock, g1Count, g1Data, g2Count, g2Data] = VERSION_L[version];
  const maxBytes = Math.floor((totalData * 8 - 12) / 8);
  const clipped = bytes.length > maxBytes ? bytes.slice(0, maxBytes) : bytes;

  const bits = [];
  const pushBits = (val, len) => {
    for (let i = len - 1; i >= 0; i--) bits.push((val >>> i) & 1);
  };
  pushBits(0b0100, 4); // Byte mode
  pushBits(clipped.length, 8);
  for (let i = 0; i < clipped.length; i++) pushBits(clipped[i], 8);

  const totalBits = totalData * 8;
  const termLen = Math.min(4, totalBits - bits.length);
  for (let i = 0; i < termLen; i++) bits.push(0);
  while (bits.length % 8 !== 0) bits.push(0);

  const data = new Uint8Array(totalData);
  let di = 0;
  for (let i = 0; i < bits.length; i += 8) {
    let b = 0;
    for (let j = 0; j < 8; j++) b = (b << 1) | bits[i + j];
    data[di++] = b;
  }
  const padBytes = [0xec, 0x11];
  let pi = 0;
  while (di < totalData) {
    data[di++] = padBytes[pi % 2];
    pi++;
  }

  const dataBlocks = [];
  const eccBlocks = [];
  let offset = 0;
  for (let i = 0; i < g1Count; i++) {
    const blk = data.slice(offset, offset + g1Data);
    offset += g1Data;
    dataBlocks.push(blk);
    eccBlocks.push(rsComputeEcc(blk, ecPerBlock));
  }
  for (let i = 0; i < g2Count; i++) {
    const blk = data.slice(offset, offset + g2Data);
    offset += g2Data;
    dataBlocks.push(blk);
    eccBlocks.push(rsComputeEcc(blk, ecPerBlock));
  }

  const out = [];
  const maxDataLen = Math.max(g1Data, g2Data);
  for (let i = 0; i < maxDataLen; i++) {
    for (let b = 0; b < dataBlocks.length; b++) {
      if (i < dataBlocks[b].length) out.push(dataBlocks[b][i]);
    }
  }
  for (let i = 0; i < ecPerBlock; i++) {
    for (let b = 0; b < eccBlocks.length; b++) out.push(eccBlocks[b][i]);
  }
  return out;
}

function bchFormatInfo(mask) {
  // ECC Level L = 01
  const data = (0b01 << 3) | mask;
  let rem = data << 10;
  for (let i = 14; i >= 10; i--) {
    if ((rem >>> i) & 1) rem ^= 0x537 << (i - 10);
  }
  return ((data << 10) | rem) ^ 0x5412;
}

function bchVersionInfo(version) {
  let rem = version << 12;
  for (let i = 17; i >= 12; i--) {
    if ((rem >>> i) & 1) rem ^= 0x1f25 << (i - 12);
  }
  return (version << 12) | rem;
}

function createBaseMatrix(version) {
  const size = 17 + version * 4;
  const grid = Array.from({ length: size }, () => new Int8Array(size).fill(-1));
  const reserved = Array.from({ length: size }, () => new Uint8Array(size));

  const setModule = (r, c, val) => {
    if (r >= 0 && r < size && c >= 0 && c < size) {
      grid[r][c] = val ? 1 : 0;
      reserved[r][c] = 1;
    }
  };

  const placeFinder = (row, col) => {
    for (let dr = -1; dr <= 7; dr++) {
      for (let dc = -1; dc <= 7; dc++) {
        const r = row + dr;
        const c = col + dc;
        if (r < 0 || r >= size || c < 0 || c >= size) continue;
        const inOuter = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
        const dark =
          inOuter &&
          (dr === 0 ||
            dr === 6 ||
            dc === 0 ||
            dc === 6 ||
            (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4));
        setModule(r, c, dark);
      }
    }
  };

  placeFinder(0, 0);
  placeFinder(0, size - 7);
  placeFinder(size - 7, 0);

  // Timing patterns
  for (let i = 8; i < size - 8; i++) {
    setModule(6, i, i % 2 === 0);
    setModule(i, 6, i % 2 === 0);
  }

  // Alignment patterns
  const pos = ALIGN_POS[version];
  for (let i = 0; i < pos.length; i++) {
    for (let j = 0; j < pos.length; j++) {
      const r = pos[i];
      const c = pos[j];
      if (reserved[r][c]) continue;
      for (let dr = -2; dr <= 2; dr++) {
        for (let dc = -2; dc <= 2; dc++) {
          const dark = Math.max(Math.abs(dr), Math.abs(dc)) !== 1;
          setModule(r + dr, c + dc, dark);
        }
      }
    }
  }

  // Reserve format info areas
  for (let i = 0; i <= 8; i++) {
    if (i !== 6) {
      if (!reserved[8][i]) setModule(8, i, false);
      if (!reserved[i][8]) setModule(i, 8, false);
    }
  }
  for (let i = 0; i < 8; i++) {
    setModule(8, size - 1 - i, false);
    setModule(size - 1 - i, 8, false);
  }
  // Dark module
  setModule(size - 8, 8, true);

  // Version info (versions >= 7)
  if (version >= 7) {
    const vInfo = bchVersionInfo(version);
    for (let i = 0; i < 18; i++) {
      const bit = ((vInfo >>> i) & 1) === 1;
      const a = Math.floor(i / 3);
      const b = i % 3;
      setModule(size - 11 + b, a, bit);
      setModule(a, size - 11 + b, bit);
    }
  }

  return { size, grid, reserved };
}

function applyMaskAndFormat(base, codewords, mask) {
  const { size, reserved } = base;
  const grid = base.grid.map((row) => new Int8Array(row));

  const bits = [];
  for (let i = 0; i < codewords.length; i++) {
    for (let b = 7; b >= 0; b--) bits.push((codewords[i] >>> b) & 1);
  }

  let bi = 0;
  let upward = true;
  for (let col = size - 1; col >= 1; col -= 2) {
    if (col === 6) col--;
    for (let step = 0; step < size; step++) {
      const r = upward ? size - 1 - step : step;
      for (let dc = 0; dc < 2; dc++) {
        const c = col - dc;
        if (reserved[r][c]) continue;
        let bit = bi < bits.length ? bits[bi++] : 0;
        const flip =
          (mask === 0 && (r + c) % 2 === 0) ||
          (mask === 1 && r % 2 === 0) ||
          (mask === 2 && c % 3 === 0) ||
          (mask === 3 && (r + c) % 3 === 0) ||
          (mask === 4 && (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0) ||
          (mask === 5 && ((r * c) % 2) + ((r * c) % 3) === 0) ||
          (mask === 6 && (((r * c) % 2) + ((r * c) % 3)) % 2 === 0) ||
          (mask === 7 && (((r + c) % 2) + ((r * c) % 3)) % 2 === 0);
        grid[r][c] = flip ? bit ^ 1 : bit;
      }
    }
    upward = !upward;
  }

  const fmt = bchFormatInfo(mask);
  for (let i = 0; i <= 5; i++) {
    const bit = (fmt >>> i) & 1;
    grid[8][i] = bit;
    grid[size - 1 - i][8] = bit;
  }
  grid[8][7] = (fmt >>> 6) & 1;
  grid[size - 7][8] = (fmt >>> 6) & 1;
  grid[8][8] = (fmt >>> 7) & 1;
  grid[8][size - 8] = (fmt >>> 7) & 1;
  grid[7][8] = (fmt >>> 8) & 1;
  grid[8][size - 7] = (fmt >>> 8) & 1;
  for (let i = 9; i <= 14; i++) {
    const bit = (fmt >>> i) & 1;
    grid[14 - i][8] = bit;
    grid[8][size - 15 + i] = bit;
  }
  grid[size - 8][8] = 1;
  return grid;
}

function penaltyScore(grid) {
  const n = grid.length;
  let score = 0;
  for (let r = 0; r < n; r++) {
    let run = 1;
    for (let c = 1; c < n; c++) {
      if (grid[r][c] === grid[r][c - 1]) {
        run++;
        if (run === 5) score += 3;
        else if (run > 5) score += 1;
      } else {
        run = 1;
      }
    }
  }
  for (let c = 0; c < n; c++) {
    let run = 1;
    for (let r = 1; r < n; r++) {
      if (grid[r][c] === grid[r - 1][c]) {
        run++;
        if (run === 5) score += 3;
        else if (run > 5) score += 1;
      } else {
        run = 1;
      }
    }
  }
  for (let r = 0; r < n - 1; r++) {
    for (let c = 0; c < n - 1; c++) {
      const v = grid[r][c];
      if (grid[r][c + 1] === v && grid[r + 1][c] === v && grid[r + 1][c + 1] === v) {
        score += 3;
      }
    }
  }
  return score;
}

export function generateQrSvg(text, pixelSize = 208) {
  const bytes = new TextEncoder().encode(String(text || ""));
  const version = selectVersion(bytes.length);
  const codewords = encodeCodewords(bytes, version);
  const base = createBaseMatrix(version);

  let bestGrid = null;
  let bestScore = Infinity;
  for (let mask = 0; mask < 8; mask++) {
    const g = applyMaskAndFormat(base, codewords, mask);
    const s = penaltyScore(g);
    if (s < bestScore) {
      bestScore = s;
      bestGrid = g;
    }
  }

  const n = bestGrid.length;
  const quiet = 2;
  const viewSize = n + quiet * 2;
  const paths = [];
  for (let r = 0; r < n; r++) {
    for (let c = 0; c < n; c++) {
      if (bestGrid[r][c] === 1) {
        paths.push(`M${c + quiet},${r + quiet}h1v1h-1z`);
      }
    }
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${viewSize} ${viewSize}" width="${pixelSize}" height="${pixelSize}" shape-rendering="crispEdges" role="img" aria-label="QR Code do perfil"><rect width="${viewSize}" height="${viewSize}" fill="#ffffff"/><path d="${paths.join("")}" fill="#000000"/></svg>`;
}
