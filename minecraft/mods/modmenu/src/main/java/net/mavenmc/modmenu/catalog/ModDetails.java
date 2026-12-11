package net.mavenmc.modmenu.catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

/**
 * Additional information for the details panel, loaded only for the selected mod.
 *
 * @param licenses     declared licenses
 * @param authors      authors with optional contact (e-mail, homepage)
 * @param contributors contributors with optional contact
 * @param website      homepage URL or {@code null}
 * @param source       source code URL or {@code null}
 * @param issues       issue tracker URL or {@code null}
 * @param otherLinks   further links (label → URL) from contact info and {@code custom.modmenu.links}
 * @param dependencies declared relations with their status
 */
public record ModDetails(List<String> licenses, List<Credit> authors, List<Credit> contributors, String website, String source, String issues,
                        Map<String, String> otherLinks, List<DependencyInfo> dependencies) {

    /**
     * A person named in the mod's metadata.
     *
     * @param name     display name
     * @param email    e-mail address or {@code null}
     * @param homepage homepage URL or {@code null}
     */
    public record Credit(String name, String email, String homepage) {
        static Credit of(Person person) {
            ContactInformation contact = person.getContact();
            return new Credit(person.getName(), contact.get("email").orElse(null), contact.get("homepage").orElse(null));
        }

        /** Link that clicking the name opens: the e-mail address (mailto) first, then the homepage, or {@code null}. */
        public String link() {
            return email != null ? "mailto:" + email : homepage;
        }
    }

    public static Optional<ModDetails> load(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).map(ModContainer::getMetadata).map(ModDetails::of);
    }

    private static ModDetails of(ModMetadata metadata) {
        ContactInformation contact = metadata.getContact();
        Map<String, String> other = new LinkedHashMap<>();
        contact.asMap().forEach((key, url) -> {
            if (!key.equals("homepage") && !key.equals("sources") && !key.equals("issues")) {
                other.put(key, url);
            }
        });
        CustomValue modmenu = metadata.getCustomValue("modmenu");
        if (modmenu != null && modmenu.getType() == CustomValue.CvType.OBJECT) {
            CustomValue links = modmenu.getAsObject().get("links");
            if (links != null && links.getType() == CustomValue.CvType.OBJECT) {
                for (Map.Entry<String, CustomValue> link : links.getAsObject()) {
                    if (link.getValue().getType() == CustomValue.CvType.STRING) {
                        other.put(link.getKey(), link.getValue().getAsString());
                    }
                }
            }
        }

        List<DependencyInfo> dependencies = new ArrayList<>();
        for (ModDependency dependency : metadata.getDependencies()) {
            DependencyInfo.Kind kind = switch (dependency.getKind()) {
                case DEPENDS -> DependencyInfo.Kind.REQUIRED;
                case RECOMMENDS -> DependencyInfo.Kind.RECOMMENDED;
                case SUGGESTS -> DependencyInfo.Kind.SUGGESTED;
                case CONFLICTS -> DependencyInfo.Kind.CONFLICTS;
                case BREAKS -> DependencyInfo.Kind.BREAKS;
            };
            Optional<ModContainer> installed = FabricLoader.getInstance().getModContainer(dependency.getModId());
            boolean matches = installed.map(c -> dependency.matches(c.getMetadata().getVersion())).orElse(false);
            String requirement = String.join(" || ", dependency.getVersionRequirements().stream().map(Object::toString).toList());
            dependencies.add(new DependencyInfo(dependency.getModId(), kind, requirement,
                    installed.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(null),
                    DependencyInfo.evaluate(kind, installed.isPresent(), matches)));
        }

        return new ModDetails(List.copyOf(metadata.getLicense()),
                metadata.getAuthors().stream().map(Credit::of).toList(),
                metadata.getContributors().stream().map(Credit::of).toList(),
                contact.get("homepage").orElse(null), contact.get("sources").orElse(null), contact.get("issues").orElse(null),
                other, List.copyOf(dependencies));
    }
}
