package io.github.damienllado.snapkeymapper;

import android.content.Context;
import android.os.Build;
import android.sun.security.x509.AlgorithmId;
import android.sun.security.x509.CertificateAlgorithmId;
import android.sun.security.x509.CertificateExtensions;
import android.sun.security.x509.CertificateIssuerName;
import android.sun.security.x509.CertificateSerialNumber;
import android.sun.security.x509.CertificateSubjectName;
import android.sun.security.x509.CertificateValidity;
import android.sun.security.x509.CertificateVersion;
import android.sun.security.x509.CertificateX509Key;
import android.sun.security.x509.KeyIdentifier;
import android.sun.security.x509.PrivateKeyUsageExtension;
import android.sun.security.x509.SubjectKeyIdentifierExtension;
import android.sun.security.x509.X500Name;
import android.sun.security.x509.X509CertImpl;
import android.sun.security.x509.X509CertInfo;

import java.io.File;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.util.Date;

import io.github.muntashirakon.adb.AbsAdbConnectionManager;

/**
 * ADB identity of the app: a key pair made on the phone, kept in memory only, one per process.
 * One per process because libadb builds its TLS context once, with the first key it sees, and keeps it: a new key
 * for a second try in the same process was paired, then refused at the connection ("ADB pairing is required").
 */
final class Adb extends AbsAdbConnectionManager {
    private static PrivateKey key;
    private static Certificate cert;

    Adb(Context c) throws Exception {
        setApi(Build.VERSION.SDK_INT);
        synchronized (Adb.class) {
            if (key == null) make();
        }
    }

    private static void make() throws Exception {
        KeyPair pair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        String algo = "SHA512withRSA";
        Date from = new Date(), to = new Date(from.getTime() + 86400000L * 365);
        X500Name name = new X500Name("CN=SnapKey Mapper");
        CertificateExtensions ext = new CertificateExtensions();
        ext.set("SubjectKeyIdentifier", new SubjectKeyIdentifierExtension(new KeyIdentifier(pair.getPublic()).getIdentifier()));
        ext.set("PrivateKeyUsage", new PrivateKeyUsageExtension(from, to));
        X509CertInfo info = new X509CertInfo();
        info.set("version", new CertificateVersion(2));
        info.set("serialNumber", new CertificateSerialNumber(new SecureRandom().nextInt() & Integer.MAX_VALUE));
        info.set("algorithmID", new CertificateAlgorithmId(AlgorithmId.get(algo)));
        info.set("subject", new CertificateSubjectName(name));
        info.set("issuer", new CertificateIssuerName(name));
        info.set("key", new CertificateX509Key(pair.getPublic()));
        info.set("validity", new CertificateValidity(from, to));
        info.set("extensions", ext);
        X509CertImpl made = new X509CertImpl(info);
        made.sign(pair.getPrivate(), algo);
        key = pair.getPrivate();
        cert = made;
    }

    /** Deletes the key files that versions up to 1.0.16 wrote (the key now lives in memory only, and dies with the process). */
    static void forget(Context c) {
        new File(c.getFilesDir(), "adbkey.pk8").delete();
        new File(c.getFilesDir(), "adbkey.crt").delete();
    }

    @Override protected PrivateKey getPrivateKey() { return key; }
    @Override protected Certificate getCertificate() { return cert; }
    @Override protected String getDeviceName() { return "SnapKey Mapper"; }
}
