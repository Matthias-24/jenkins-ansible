# Jenkins Job DSL

## Master-Seed (aktuelle Einrichtung)

Der Freestyle-Job `master-seed` läuft auf dem eingebauten Jenkins-Node, checkt Git aus und verarbeitet `dsl-jobs/**/*.groovy`, auch in Unterverzeichnissen. Dafür muss der eingebaute Node einen Executor haben. Der Job läuft alle 30 Minuten (`H/30 * * * *`) und kann manuell gestartet werden. Fehlende DSL-Dateien führen zu einem Fehler; entfernte Jobs werden nicht automatisch gelöscht.

1. Änderungen einschließlich `dsl-jobs` committen und auf den konfigurierten Branch pushen. Jenkins sieht keine uncommitteten lokalen Dateien.
2. Die Ansible-Rolle auf dem Mac ausführen: `./ansiblew -i inventory/localhost.yml site.yml`.
3. Jenkins neu starten, damit das installierte `init.groovy.d/master-seed.groovy` geladen wird. Das Playbook startet einen bereits laufenden Container nicht zwangsläufig neu.
4. In Jenkins `master-seed` öffnen und mit **Build Now** testen. Danach läuft der Job alle 30 Minuten.

Die Rollen-Defaults `jenkins_docker_seed_repo_url`, `jenkins_docker_seed_branch`, `jenkins_docker_seed_credentials_id` und `jenkins_docker_seed_cron` steuern die erstmalige Einrichtung. Bei einem privaten Repository die ID eines vorhandenen Jenkins-SSH-Credentials konfigurieren; Git und die GitHub-Host-Key-Verifikation müssen auf dem Agent funktionieren. Der Seed wird nur angelegt, wenn er noch nicht existiert. Spätere Änderungen müssen in der Jenkins-Jobkonfiguration erfolgen.

Der Seed läuft in der Groovy-Sandbox. Falls Jenkins eine Freigabe verlangt, muss ein Administrator diese unter **Manage Jenkins → In-process Script Approval** prüfen. Nur vertrauenswürdige Personen dürfen den DSL-Branch ändern.

## Frühere manuelle Einrichtung

Die nachfolgenden Hinweise beschreiben die frühere manuelle Einrichtung und sind für `master-seed` nicht erforderlich.

`jobs.groovy` definiert zwei Jobs:

- `shell-script-example`: führt den Inhalt des Parameters `SCRIPT` auf dem Agent aus.
- `seed-dsl-jobs`: lädt das Repository und wendet `dsl-jobs/jobs.groovy` mit dem Job-DSL-Plugin an.
- `deploy-jenkins-ansible`: checkt das Repository aus und führt `site.yml` über `ansiblew` aus.

## Einmaliges Deployment

1. In Jenkins unter **Manage Jenkins → Plugins** das Plugin **Job DSL** installieren.
2. Unter **New Item** einen Job vom Typ **Freestyle project** anlegen: `seed-dsl-jobs`.
3. Im Seed-Job unter **Source Code Management → Git** dieses Repository konfigurieren:
   `git@github.com:Matthias-24/jenkins-ansible.git`, Branch `main`.
   Bei einem privaten Repository zusätzlich passende Jenkins-Credentials auswählen.
4. Unter **Build → Add build step → Process Job DSLs** eintragen:

   ```text
   dsl-jobs/jobs.groovy
   ```

   Optional **Delete previously generated jobs** aktivieren, wenn die DSL-Datei die alleinige Quelle der erzeugten Jobs sein soll.
5. Den Seed-Job speichern und einmal ausführen. Danach existieren `shell-script-example` und `seed-dsl-jobs`.

## Pipeline-Variante

```groovy
pipeline {
    agent any
    stages {
        stage('Generate jobs') {
            steps {
                jobDsl(
                    targets: 'dsl-jobs/jobs.groovy',
                    removedJobAction: 'DELETE',
                    removedViewAction: 'DELETE',
                    lookupStrategy: 'JENKINS_ROOT'
                )
            }
        }
    }
}
```

Die Pipeline muss im Repository-Checkout laufen. Für ein automatisches Deployment kann der Seed-Job per SCM-Webhook oder Polling gestartet werden.

## Ansible-Rollout

Nach dem ersten Lauf des Seed-Jobs den Job `deploy-jenkins-ansible` starten. Der Job verwendet den Branch `main` und führt aus:

```bash
./ansiblew -i inventory/localhost.yml site.yml
```

Für einen anderen Branch den Branch im DSL-Skript ändern. Zusätzliche Argumente können über `ANSIBLE_EXTRA_ARGS` übergeben werden. Ein Vault-Passwort sollte nicht als normaler Job-Parameter verwendet werden; dafür besser ein Jenkins-Credential mit Maskierung und `withCredentials` beziehungsweise Credentials Binding konfigurieren.

## Sicherheit

`SCRIPT` wird direkt auf dem Jenkins-Agent ausgeführt. Den Job daher nur für vertrauenswürdige Benutzer freigeben und die Agent-Rechte möglichst einschränken. Für feste Abläufe besser ein versioniertes Skript aus dem Repository ausführen und keine freien Skriptparameter anbieten.
