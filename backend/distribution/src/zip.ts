/**
 * Minimal ZIP reader (central directory + stored/deflate entries), enough to read fabric.mod.json and the
 * icon from a mod jar without third-party dependencies.
 */
import { inflateRawSync } from "node:zlib";

const EOCD_SIGNATURE = 0x06054b50;
const CENTRAL_SIGNATURE = 0x02014b50;
const LOCAL_SIGNATURE = 0x04034b50;
const MAX_ENTRY_BYTES = 16 * 1024 * 1024;
const MAX_ENTRIES = 100_000;

export interface ZipEntry {
  name: string;
  method: number;
  compressedSize: number;
  localHeaderOffset: number;
}

export function listEntries(zip: Buffer): ZipEntry[] {
  let eocd = -1;
  for (let i = zip.length - 22; i >= Math.max(0, zip.length - 65557); i--) {
    if (zip.readUInt32LE(i) === EOCD_SIGNATURE) {
      eocd = i;
      break;
    }
  }
  if (eocd < 0) {
    throw new Error("not a zip file (end of central directory not found)");
  }
  const count = zip.readUInt16LE(eocd + 10);
  if (count > MAX_ENTRIES) {
    throw new Error("zip has too many entries");
  }
  let offset = zip.readUInt32LE(eocd + 16);
  const entries: ZipEntry[] = [];
  for (let i = 0; i < count; i++) {
    if (zip.readUInt32LE(offset) !== CENTRAL_SIGNATURE) {
      throw new Error("corrupt zip central directory");
    }
    const method = zip.readUInt16LE(offset + 10);
    const compressedSize = zip.readUInt32LE(offset + 20);
    const nameLength = zip.readUInt16LE(offset + 28);
    const extraLength = zip.readUInt16LE(offset + 30);
    const commentLength = zip.readUInt16LE(offset + 32);
    const localHeaderOffset = zip.readUInt32LE(offset + 42);
    const name = zip.toString("utf8", offset + 46, offset + 46 + nameLength);
    entries.push({ name, method, compressedSize, localHeaderOffset });
    offset += 46 + nameLength + extraLength + commentLength;
  }
  return entries;
}

export function readEntry(zip: Buffer, name: string): Buffer | undefined {
  const entry = listEntries(zip).find((e) => e.name === name);
  if (!entry) {
    return undefined;
  }
  const local = entry.localHeaderOffset;
  if (zip.readUInt32LE(local) !== LOCAL_SIGNATURE) {
    throw new Error(`corrupt local header for ${name}`);
  }
  const dataStart = local + 30 + zip.readUInt16LE(local + 26) + zip.readUInt16LE(local + 28);
  const data = zip.subarray(dataStart, dataStart + entry.compressedSize);
  if (entry.method === 0) {
    return Buffer.from(data);
  }
  if (entry.method === 8) {
    // Only small metadata (fabric.mod.json, icon) is read: refuse "zip bombs".
    return inflateRawSync(data, { maxOutputLength: MAX_ENTRY_BYTES });
  }
  throw new Error(`unsupported compression method ${entry.method} for ${name}`);
}
