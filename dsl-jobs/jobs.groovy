// Jenkins Job DSL definitions.
// The seed job should execute this file with the Job DSL build step.

job('shell-script-example') {
    description('Führt ein frei übergebenes Shell-Skript auf dem Jenkins-Agent aus.')

    parameters {
        textParam('SCRIPT', '''#!/usr/bin/env bash
set -euo pipefail

echo "Hello from Jenkins"
echo "Host: $(hostname)"
''', 'Shell-Skript, das ausgeführt werden soll')
    }

    wrappers {
        timestamps()
    }

    steps {
        shell('''#!/usr/bin/env bash
set -euo pipefail

cat > script-to-run.sh <<'SCRIPT_EOF'
${SCRIPT}
SCRIPT_EOF

chmod 700 script-to-run.sh
./script-to-run.sh
''')
    }

    publishers {
        mailer('', false, false)
    }
}

job('deploy-jenkins-ansible') {
    description('Rollt Jenkins mit dem Ansible-Playbook site.yml aus.')

    parameters {
        stringParam('ANSIBLE_EXTRA_ARGS', '', 'Optionale Argumente, z. B. --ask-vault-pass')
    }

    scm {
        git('git@github.com:Matthias-24/jenkins-ansible.git', '*/main')
    }

    wrappers {
        timestamps()
    }

    steps {
        shell('''#!/usr/bin/env bash
set -euo pipefail

chmod 700 ansiblew
./ansiblew -i inventory/localhost.yml site.yml ${ANSIBLE_EXTRA_ARGS}
''')
    }
}
