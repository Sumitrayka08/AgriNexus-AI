const DB_NAME = 'agrinexus_offline_db';
const DB_VERSION = 1;
const STORE_NAME = 'scan_queue';
export const QUEUE_CHANGED_EVENT = 'agrinexus-offline-queue-changed';

let memoryQueue = [];
let memoryIdCounter = 1;

function notifyQueueChanged() {
  if (typeof window !== 'undefined' && typeof window.dispatchEvent === 'function') {
    window.dispatchEvent(new CustomEvent(QUEUE_CHANGED_EVENT));
  }
}

function hasIndexedDb() {
  return typeof indexedDB !== 'undefined';
}

function openQueueDb() {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION);
    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains(STORE_NAME)) {
        db.createObjectStore(STORE_NAME, { keyPath: 'id', autoIncrement: true });
      }
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error || new Error('Failed to open IndexedDB'));
  });
}

async function fileToBytes(file) {
  if (typeof file.arrayBuffer === 'function') {
    return new Uint8Array(await file.arrayBuffer());
  }
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(new Uint8Array(reader.result));
    reader.onerror = () => reject(reader.error || new Error('Failed to read file bytes'));
    reader.readAsArrayBuffer(file);
  });
}

export async function enqueueOfflineScan({ file, crop = '', gradcam = true }) {
  if (!file) {
    throw new Error('Image file is required to queue an offline scan');
  }
  const bytes = await fileToBytes(file);
  const record = {
    fileName: file.name || 'queued-leaf.jpg',
    mimeType: file.type || 'image/jpeg',
    size: file.size || bytes.byteLength,
    crop: crop || '',
    gradcam: Boolean(gradcam),
    bytes,
    createdAt: new Date().toISOString(),
  };

  if (!hasIndexedDb()) {
    const inserted = { ...record, id: memoryIdCounter++ };
    memoryQueue.push(inserted);
    notifyQueueChanged();
    return inserted;
  }

  const db = await openQueueDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    const store = tx.objectStore(STORE_NAME);
    const req = store.add(record);
    let insertedId = null;
    req.onsuccess = () => {
      insertedId = req.result;
    };
    tx.oncomplete = () => {
      db.close();
      notifyQueueChanged();
      resolve({ ...record, id: insertedId });
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error || new Error('Failed to save queued scan'));
    };
  });
}

export async function listOfflineScans() {
  if (!hasIndexedDb()) {
    return [...memoryQueue];
  }

  const db = await openQueueDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readonly');
    const store = tx.objectStore(STORE_NAME);
    const req = store.getAll();
    req.onsuccess = () => {
      db.close();
      resolve(req.result || []);
    };
    req.onerror = () => {
      db.close();
      reject(req.error || new Error('Failed to list queued scans'));
    };
  });
}

export async function removeOfflineScan(id) {
  if (!hasIndexedDb()) {
    memoryQueue = memoryQueue.filter((item) => item.id !== id);
    notifyQueueChanged();
    return;
  }

  const db = await openQueueDb();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).delete(id);
    tx.oncomplete = () => {
      db.close();
      notifyQueueChanged();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error || new Error('Failed to remove queued scan'));
    };
  });
}

export async function clearOfflineQueueForTests() {
  memoryQueue = [];
  if (!hasIndexedDb()) {
    notifyQueueChanged();
    return;
  }
  const db = await openQueueDb();
  await new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_NAME, 'readwrite');
    tx.objectStore(STORE_NAME).clear();
    tx.oncomplete = () => {
      db.close();
      notifyQueueChanged();
      resolve();
    };
    tx.onerror = () => {
      db.close();
      reject(tx.error);
    };
  });
}

export async function syncOfflineScans(analyzeImageFn) {
  const items = await listOfflineScans();
  if (items.length === 0) {
    return { syncedResults: [], failedCount: 0, remainingCount: 0 };
  }

  const syncedResults = [];
  let failedCount = 0;

  for (const item of items) {
    try {
      const file = new File([item.bytes], item.fileName, { type: item.mimeType || 'image/jpeg' });
      const result = await analyzeImageFn(file, { gradcam: item.gradcam, crop: item.crop });
      await removeOfflineScan(item.id);
      syncedResults.push({ queueId: item.id, result });
    } catch {
      failedCount += 1;
    }
  }

  const remaining = await listOfflineScans();
  return {
    syncedResults,
    failedCount,
    remainingCount: remaining.length,
  };
}
