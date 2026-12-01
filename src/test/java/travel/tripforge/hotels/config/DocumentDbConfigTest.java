package travel.tripforge.hotels.config;

import com.mongodb.MongoClientSettings;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentDbConfigTest {

    @Test
    void addsCredentialsFromSeparateProperties() {
        MongoClientSettings.Builder builder = MongoClientSettings.builder();

        new DocumentDbConfig().documentDbCustomizer("svc", "secret", "admin", "").customize(builder);

        MongoClientSettings settings = builder.build();
        assertThat(settings.getCredential().getUserName()).isEqualTo("svc");
        assertThat(settings.getCredential().getSource()).isEqualTo("admin");
        assertThat(settings.getSslSettings().isEnabled()).isFalse();
    }

    @Test
    void leavesSettingsAloneWithoutCredentials() {
        MongoClientSettings.Builder builder = MongoClientSettings.builder();

        new DocumentDbConfig().documentDbCustomizer("", "", "admin", "").customize(builder);

        assertThat(builder.build().getCredential()).isNull();
    }
}
