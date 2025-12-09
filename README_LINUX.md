# Linux Quick Reference — Essential Commands

This file collects common Linux commands and examples useful when working with Docker images, containers, or Linux hosts. It focuses on package installation with `apt`, common utilities (`vi`, `less`, `head`, `tail`), kernel and system inspection, and user/permission management.

Notes:
- Commands use Debian/Ubuntu-style syntax (`apt`, `systemctl`, `journalctl`).
- Run commands with `sudo` when elevated privileges are required.

---

## Package management (APT / apt-get)

Update package lists and upgrade installed packages:

```bash
sudo apt update                # refresh package index
sudo apt upgrade -y            # upgrade installed packages interactively
sudo apt full-upgrade -y       # upgrade including package removals/replacements
sudo apt autoremove -y         # remove unused packages
```

Install common utilities (single command):

```bash
sudo apt install -y vim less curl wget unzip tar gzip coreutils gnupg lsb-release
```

Install a single package example (e.g., `less`):

```bash
sudo apt install -y less
```

Remove a package:

```bash
sudo apt remove --purge -y package-name
sudo apt autoremove -y
```

Clean up cached packages:

```bash
sudo apt clean
```

Tip: use `apt` interactively for nicer output; `apt-get` is the lower-level tool.

---

## Editors, pagers, and text utilities

- `vi` / `vim` — text editor
- `less` — pager for long files
- `head` / `tail` — show start / end of files
- `cat`, `nl`, `sed`, `awk` — quick text processing

Examples:

```bash
vim /path/to/file              # open file in vi/vim
less /var/log/syslog           # page through a log file
tail -n 200 -f /var/log/syslog # follow the last 200 lines (similar to tail -f)
head -n 50 /var/log/syslog     # print first 50 lines
cat file.txt | less            # pipe to pager
```

If `vi` is not installed, install `vim`:

```bash
sudo apt install -y vim
```

---

## Kernel and system inspection

Check kernel version and basic system info:

```bash
uname -r                       # kernel release
uname -a                       # all kernel/system info
cat /proc/version              # kernel build/version details
lsb_release -a                 # distro and release information (Debian/Ubuntu)
```

CPU, memory, and disk info:

```bash
lscpu                          # CPU architecture and cores
free -h                        # memory usage (human readable)
df -h                          # disk usage by mounted FS
lsblk                          # block devices and partitions
```

Process and service inspection:

```bash
ps aux | less                  # view running processes
top or htop                    # interactive process viewer (install htop)
systemctl status <service>     # check systemd service status
journalctl -u <service>.service -b --no-pager  # view service logs since boot
```

Network info:

```bash
ip addr show                   # IP addresses assigned
ip route show                  # routing table
ss -tuln                       # listening TCP/UDP ports
netstat -tuln (if net-tools installed)
```

---

## Filesystem permissions and users

Basic permission and ownership commands:

```bash
ls -l /path/to/file             # list file permissions and owner
stat /path/to/file              # detailed file information

sudo chown user:group file      # change owner and group
sudo chown -R user:group dir    # recursive
sudo chmod 644 file             # set rw-r--r-- permissions
sudo chmod 755 dir              # set rwxr-xr-x permissions
sudo chmod -R 750 dir           # recursive

# setuid/setgid and sticky bits (advanced)
sudo chmod u+s /path/to/bin     # setuid
sudo chmod g+s /path/to/dir     # setgid (files in dir inherit group)
sudo chmod +t /tmp              # sticky bit
```

User management (create/modify/delete):

```bash
sudo adduser newuser            # interactively create user (recommended)
sudo useradd -m -s /bin/bash newuser  # create user with home and shell
sudo passwd newuser             # set or change password
sudo usermod -aG sudo newuser   # add user to sudoers group
sudo deluser --remove-home newuser # remove user and home
```

Check groups and sudo access:

```bash
groups username                 # show user groups
sudo -l                        # list allowed sudo commands for current user
getent group sudo               # view sudo group members
```

Edit sudoers safely:

```bash
sudo visudo                     # edit /etc/sudoers with syntax check
```

---

## File transfer and compression

```bash
tar -czvf archive.tar.gz /path/to/dir   # create gzip-compressed tar
tar -xzvf archive.tar.gz                # extract
zip -r archive.zip /path/to/dir         # create zip
unzip archive.zip                       # extract zip
scp file user@host:/path/               # copy file over SSH (from local)
rsync -avz ./local/ user@host:/remote/  # efficient sync (over SSH)
```

---

## Docker-related quick commands (Linux host)

```bash
docker ps -a                     # list containers
docker logs -f <container>       # follow container logs
docker exec -it <container> bash # open shell in running container
docker inspect <container>       # low-level info about container
docker volume ls                 # list docker volumes
docker volume inspect <volume>   # inspect volume mountpoint
```

---

## Useful troubleshooting and safety tips

- Always run `sudo apt update` before installing packages.
- Prefer `apt install -y` in scripts to avoid interactive prompts.
- Use `visudo` to edit sudoers; bad edits can lock out sudo access.
- For file ownership across bind mounts, consider `chown` inside container or use proper UID/GID mapping.
- When editing system files, keep a backup: `sudo cp /etc/foo.conf /etc/foo.conf.bak`.

---

If you want this as `README.MD` instead of `README_LINUX.md`, or want an expanded section on systemd, networking, or SELinux/AppArmor, tell me and I will update the file accordingly.

## Docker CLI Cheat Sheet (frequent → less frequent)

This quick reference lists common Docker CLI commands ordered roughly from most used to less used. Each entry includes a short description and an example.

- **docker run** — create and start a container from an image
	- Example: `docker run -d --name web -p 8080:80 nginx:latest`

- **docker pull** — download an image from a registry
	- Example: `docker pull postgres:16`

- **docker build** — build an image from a Dockerfile
	- Example: `docker build -t myapp:local .`

- **docker images** — list local images
	- Example: `docker images --format "{{.Repository}}:{{.Tag}} {{.Size}}"`

- **docker ps** — list running containers (use `-a` to list all)
	- Example: `docker ps -a`

- **docker stop / start / restart** — stop, start, or restart containers
	- Example: `docker stop my-container` / `docker start my-container`

- **docker exec** — run a command inside a running container (preferred over `attach` for interactive shells)
	- Example: `docker exec -it my-container bash`

- **docker logs** — view container logs (use `-f` to follow)
	- Example: `docker logs -f my-container`

- **docker rm / rmi** — remove containers and images
	- Example: `docker rm my-container` / `docker rmi my-image:tag`

- **docker-compose up / down** — start or stop multi-container apps (compose file)
	- Example: `docker-compose up -d --build` / `docker-compose down --volumes`

- **docker-compose logs / exec** — view logs or exec into a service defined in compose
	- Example: `docker-compose logs -f app` / `docker-compose exec app bash`

- **docker inspect** — view low-level details (JSON) for containers, images, networks, volumes
	- Example: `docker inspect my-container | jq '.[0].NetworkSettings'`

- **docker stats** — realtime container resource usage (CPU, memory, network)
	- Example: `docker stats --no-stream`

- **docker cp** — copy files between host and container
	- Example: `docker cp my-container:/app/logs/app.log ./app.log`

- **docker commit** — create a new image from a container's current state
	- Example: `docker commit my-container myrepo/myimage:snapshot`

- **docker save / docker load** — export/import images as tar archives
	- Example: `docker save myimage:tag -o myimage.tar` / `docker load -i myimage.tar`

- **docker login / logout** — authenticate to a registry (Docker Hub, GitHub Packages)
	- Example: `docker login` (prompts for username/password or PAT)

- **docker network ls / create / rm** — manage Docker networks
	- Example: `docker network create my-net` / `docker network ls`

- **docker volume ls / create / rm / inspect** — manage volumes
	- Example: `docker volume create data-vol` / `docker volume inspect data-vol`

- **docker system df / docker system prune** — disk usage and cleanup
	- Example: `docker system df` / `docker system prune --volumes --all`

- **docker info / version** — show Docker daemon info and client/server versions
	- Example: `docker info` / `docker version`

- **docker attach** — attach local STDIN/STDOUT to a running container (less commonly used; no new shell)
	- Example: `docker attach my-container`

- **docker top** — show running processes inside a container
	- Example: `docker top my-container`

- **docker export / import** — export a container filesystem as a tar and import it as an image
	- Example: `docker export my-container -o fs.tar` / `cat fs.tar | docker import - myimage:tag`

- **docker pause / unpause** — pause and unpause all processes in a container
	- Example: `docker pause my-container` / `docker unpause my-container`

- **docker update** — update resource limits of a container (CPU, memory)
	- Example: `docker update --memory 512m my-container`

- **docker events** — stream real-time events from the daemon (debugging, automation)
	- Example: `docker events --filter container=my-container`

---

Tips
- Use `--rm` with `docker run` for short-lived containers to auto-remove after exit: `docker run --rm alpine:latest echo hi`
- Use named volumes (`-v my-vol:/data`) for persistent data and bind mounts (`-v /host/path:/data`) for development.
- Prefer `docker exec -it` over `docker run` when debugging a running container.
- For complex multi-container setups, prefer `docker-compose` or `docker compose` (v2 integrated subcommand).

*** End of Linux Quick Reference ***
