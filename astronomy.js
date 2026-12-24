// Pure JS Lunar Ephemeris & Position Calculator
// Based on simplified Jean Meeus / SunCalc astronomical algorithms

const RAD = Math.PI / 180;
const DEG = 180 / Math.PI;
const DAY_MS = 1000 * 60 * 60 * 24;
const J1970 = 2440588;
const J2000 = 2451545;
const OBLIQUITY = RAD * 23.4397;

function toJulian(date) {
  return date.valueOf() / DAY_MS - 0.5 + J1970;
}

function fromJulian(j) {
  return new Date((j + 0.5 - J1970) * DAY_MS);
}

function toDays(date) {
  return toJulian(date) - J2000;
}

function rightAscension(l, b) {
  return Math.atan2(
    Math.sin(l) * Math.cos(OBLIQUITY) - Math.tan(b) * Math.sin(OBLIQUITY),
    Math.cos(l)
  );
}

function declination(l, b) {
  return Math.asin(
    Math.sin(b) * Math.cos(OBLIQUITY) +
      Math.cos(b) * Math.sin(OBLIQUITY) * Math.sin(l)
  );
}

function azimuth(H, phi, dec) {
  return Math.atan2(
    Math.sin(H),
    Math.cos(H) * Math.sin(phi) - Math.tan(dec) * Math.cos(phi)
  );
}

function altitude(H, phi, dec) {
  return Math.asin(
    Math.sin(phi) * Math.sin(dec) + Math.cos(phi) * Math.cos(dec) * Math.cos(H)
  );
}

function siderealTime(d, lw) {
  return RAD * (280.16 + 360.9856235 * d) - lw;
}

function solarMeanAnomaly(d) {
  return RAD * (357.5291 + 0.98560028 * d);
}

function eclipticLongitude(M) {
  const C =
    RAD * (1.9148 * Math.sin(M) + 0.02 * Math.sin(2 * M) + 0.0003 * Math.sin(3 * M));
  const P = RAD * 102.9372;
  return M + C + P + Math.PI;
}

function sunCoords(d) {
  const M = solarMeanAnomaly(d);
  const L = eclipticLongitude(M);
  return {
    dec: declination(L, 0),
    ra: rightAscension(L, 0),
  };
}

function moonCoords(d) {
  const L = RAD * (218.316 + 13.176396 * d); // ecliptic longitude
  const M = RAD * (134.963 + 13.064993 * d); // mean anomaly
  const F = RAD * (93.272 + 13.229350 * d);  // mean distance

  const l = L + RAD * 6.289 * Math.sin(M);
  const b = RAD * 5.128 * Math.sin(F);
  const dt = 385001 - 20905 * Math.cos(M); // distance to Earth in km

  return {
    ra: rightAscension(l, b),
    dec: declination(l, b),
    dist: dt,
  };
}

function getMoonPosition(date, lat, lon) {
  const lw = RAD * -lon;
  const phi = RAD * lat;
  const d = toDays(date);
  const c = moonCoords(d);
  const H = siderealTime(d, lw) - c.ra;
  let h = altitude(H, phi, c.dec);

  // Refraction correction
  h = h + RAD * 0.017 / Math.tan(h + RAD * 10.26 / (h + RAD * 5.10));

  // Azimuth measured from North clockwise (0 = N, 90 = E, 180 = S, 270 = W)
  const azFromSouth = azimuth(H, phi, c.dec);
  const azFromNorth = (azFromSouth * DEG + 180 + 360) % 360;

  return {
    azimuth: azFromNorth,
    altitude: h * DEG,
    distance: c.dist,
    angularDiameterArcmin: (3474.8 / c.dist) * DEG * 60, // Moon diameter 3474.8 km
  };
}

function getMoonIllumination(date) {
  const d = toDays(date);
  const s = sunCoords(d);
  const m = moonCoords(d);

  const sdist = 149598000; // km
  const phi = Math.acos(
    Math.sin(s.dec) * Math.sin(m.dec) +
      Math.cos(s.dec) * Math.cos(m.dec) * Math.cos(s.ra - m.ra)
  );
  const inc = Math.atan2(sdist * Math.sin(phi), m.dist - sdist * Math.cos(phi));
  const angle = Math.atan2(
    Math.cos(s.dec) * Math.sin(s.ra - m.ra),
    Math.sin(s.dec) * Math.cos(m.dec) -
      Math.cos(s.dec) * Math.sin(m.dec) * Math.cos(s.ra - m.ra)
  );

  const fraction = (1 + Math.cos(inc)) / 2;
  const phase = 0.5 + (0.5 * inc * (angle < 0 ? -1 : 1)) / Math.PI;
  const normalizedPhase = (phase + 1) % 1;

  return {
    fraction,
    phase: normalizedPhase,
    angle,
    lunarAge: normalizedPhase * 29.530588,
  };
}

function getPhaseName(phase) {
  if (phase < 0.03 || phase >= 0.97) return "新月 (朔)";
  if (phase < 0.22) return "蛾眉月";
  if (phase < 0.28) return "上弦月";
  if (phase < 0.47) return "盈凸月";
  if (phase < 0.53) return "满月 (望)";
  if (phase < 0.72) return "亏凸月";
  if (phase < 0.78) return "下弦月";
  return "残月";
}

function getMoonTimes(date, lat, lon) {
  const start = new Date(date.getFullYear(), date.getMonth(), date.getDate(), 0, 0, 0);
  const stepMinutes = 10;
  let prevAlt = getMoonPosition(start, lat, lon).altitude;
  let rise = null;
  let set = null;
  let maxAlt = -90;
  let transit = null;

  for (let m = stepMinutes; m <= 24 * 60; m += stepMinutes) {
    const t = new Date(start.getTime() + m * 60000);
    const pos = getMoonPosition(t, lat, lon);
    if (pos.altitude > maxAlt) {
      maxAlt = pos.altitude;
      transit = t;
    }
    if (prevAlt <= 0 && pos.altitude > 0 && !rise) {
      rise = t;
    }
    if (prevAlt >= 0 && pos.altitude < 0 && !set) {
      set = t;
    }
    prevAlt = pos.altitude;
  }

  return { rise, set, transit, maxAlt };
}

window.LunarAstro = {
  getMoonPosition,
  getMoonIllumination,
  getPhaseName,
  getMoonTimes,
};
