let catalogPromise;

export function normalizeHondaEcmId(value) {
  const id = String(value ?? '').replace(/\s+/g, '').toUpperCase();
  return /^[0-9A-F]{10}$/.test(id) ? id : null;
}

export function findHondaEcmProfiles(ecmId, catalog) {
  const id = normalizeHondaEcmId(ecmId);
  if (!id || !Array.isArray(catalog?.profiles)) return [];
  return catalog.profiles.filter((profile) => profile.ecmId === id);
}

/** Profile match state is metadata-only; it never grants protocol/write capabilities. */
export function resolveHondaEcmProfile(ecmId, catalog) {
  const id = normalizeHondaEcmId(ecmId);
  if (!id) return { status: 'unknown', ecmId: null, profiles: [] };
  const profiles = findHondaEcmProfiles(id, catalog);
  if (!profiles.length) return { status: 'unknown', ecmId: id, profiles: [] };
  const variants = new Set(profiles.map((p) => JSON.stringify([
    p.checksumOffset, p.flashSize, p.memoryOffset, p.mcuType, p.rawColumns,
  ])));
  return {
    status: variants.size > 1 ? 'ambiguous' : 'exact',
    ecmId: id,
    profiles,
    metadata: variants.size === 1 ? profiles[0] : null,
    capabilities: ['identify_metadata'],
  };
}

export async function loadHondaEcmCatalog() {
  if (!catalogPromise) {
    const url = new URL('../../data/honda-ecu-id-profiles.json', import.meta.url);
    catalogPromise = fetch(url).then((response) => {
      if (!response.ok) throw new Error(`ECU profile catalog unavailable (${response.status})`);
      return response.json();
    }).catch((error) => {
      catalogPromise = null;
      throw error;
    });
  }
  return catalogPromise;
}
