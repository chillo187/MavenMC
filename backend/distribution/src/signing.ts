/**
 * Ed25519 signatures for the catalog. The private key never enters the repository: locally it lives in an
 * ignored folder, in CI it is a GitHub secret. The public key is shipped with the launcher.
 */
import { createHash, createPrivateKey, createPublicKey, generateKeyPairSync, sign, verify, type KeyObject } from "node:crypto";

export function generateKeyPair(): { privatePem: string; publicPem: string } {
  const { privateKey, publicKey } = generateKeyPairSync("ed25519");
  return {
    privatePem: privateKey.export({ type: "pkcs8", format: "pem" }).toString(),
    publicPem: publicKey.export({ type: "spki", format: "pem" }).toString(),
  };
}

export function signBytes(data: Buffer, privatePem: string): string {
  return sign(null, data, createPrivateKey(privatePem)).toString("base64") + "\n";
}

export function verifyBytes(data: Buffer, signatureBase64: string, publicPem: string | KeyObject): boolean {
  const key = typeof publicPem === "string" ? createPublicKey(publicPem) : publicPem;
  try {
    return verify(null, data, key, Buffer.from(signatureBase64.trim(), "base64"));
  } catch {
    return false;
  }
}

export function sha512Hex(data: Buffer): string {
  return createHash("sha512").update(data).digest("hex");
}

/** Public key (PEM) belonging to a private key – lets CI derive and check the public key from the secret. */
export function publicKeyOf(privatePem: string): string {
  const key = createPrivateKey(privatePem);
  if (key.asymmetricKeyType !== "ed25519") {
    throw new Error(`signing key must be Ed25519, got ${key.asymmetricKeyType}`);
  }
  return createPublicKey(key).export({ type: "spki", format: "pem" }).toString();
}
