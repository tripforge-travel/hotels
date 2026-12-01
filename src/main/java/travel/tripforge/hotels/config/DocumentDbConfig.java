package travel.tripforge.hotels.config;

import com.mongodb.MongoCredential;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/**
 * DocumentDB connection: the URI (MONGO_URI) has no credentials; they come from MONGO_USERNAME /
 * MONGO_PASSWORD. When MONGO_TLS_CA_FILE is set, TLS trusts the CA bundle in that file.
 */
@Configuration
public class DocumentDbConfig {

    @Bean
    MongoClientSettingsBuilderCustomizer documentDbCustomizer(
            @Value("${tripforge.mongo.username:}") String username,
            @Value("${tripforge.mongo.password:}") String password,
            @Value("${tripforge.mongo.auth-source:admin}") String authSource,
            @Value("${tripforge.mongo.tls-ca-file:}") String caFile) {
        return builder -> {
            if (StringUtils.hasText(username)) {
                builder.credential(MongoCredential.createCredential(username, authSource, password.toCharArray()));
            }
            if (StringUtils.hasText(caFile)) {
                SSLContext context = sslContext(Path.of(caFile));
                builder.applyToSslSettings(ssl -> ssl.enabled(true).context(context));
            }
        };
    }

    static SSLContext sslContext(Path caBundle) {
        try (InputStream in = Files.newInputStream(caBundle)) {
            KeyStore trust = KeyStore.getInstance(KeyStore.getDefaultType());
            trust.load(null, null);
            int i = 0;
            for (Certificate cert : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
                trust.setCertificateEntry("ca-" + i++, cert);
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(trust);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, tmf.getTrustManagers(), null);
            return context;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read CA bundle " + caBundle, e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Invalid CA bundle " + caBundle, e);
        }
    }
}
