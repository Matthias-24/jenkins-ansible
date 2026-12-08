# Jenkins in Docker on macOS 

This Ansible project runs the official Jenkins LTS Docker image using Docker Desktop for Mac.
Jenkins data is persisted under `data/jenkins`, and plugins are installed before the Jenkins container starts.

## Prerequisites

- Docker Desktop for Mac is installed and running.
- Ansible is installed.
- The Docker collection is installed:

```bash
ansible-galaxy collection install -r collections/requirements.yml
```

## Run

From this directory:

```bash
ansible-playbook -i inventory/localhost.yml site.yml
```

Open <http://localhost:8080>. The initial admin password is available with:

```bash
docker exec jenkins cat /var/jenkins_home/secrets/initialAdminPassword
```

## Customize plugins

Override the defaults without editing the role:

```bash
ansible-playbook -i inventory/localhost.yml site.yml \
  -e 'jenkins_docker_plugins=[git,workflow-aggregator,pipeline-stage-view,credentials-binding]'
```

## macOS notes

- The role talks to Docker Desktop through the local Docker socket; no Linux systemd/service setup is used.
- Docker Desktop must allow file sharing for the project directory if the bind mount is rejected.
- The Jenkins container runs Linux inside Docker Desktop's Linux VM, which is expected on macOS.

## Workspace and credentials with Ansible Vault

The Mac directory `/Users/matthiaslange/work/jenkins-workspace` is mounted at `/var/jenkins_home/workspace`.

```bash
mkdir -p group_vars/localhost
cp group_vars/localhost/vault.yml.example group_vars/localhost/vault.yml
ansible-vault encrypt group_vars/localhost/vault.yml
ansible-playbook -i inventory/localhost.yml site.yml --ask-vault-pass
```

Credentials from the encrypted file are created by a Jenkins startup Groovy script. Never commit the unencrypted `vault.yml`.
