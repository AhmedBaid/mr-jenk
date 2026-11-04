mkdir -p ~/bin
cd /tmp

curl -LO https://bin.equinox.io/c/bNyj1mQVY4c/ngrok-v3-stable-linux-amd64.tgz

tar -xzf ngrok-v3-stable-linux-amd64.tgz

mv ngrok ~/bin/

echo 'export PATH="$HOME/bin:$PATH"' >> ~/.bashrc

# ngrok config add-authtoken YOUR_TOKEN

# ngrok http (port_number)

# https://usable-alto-spouse.ngrok-free.dev/github-webhook/