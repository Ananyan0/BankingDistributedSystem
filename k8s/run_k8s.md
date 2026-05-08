# 1. Start Minikube with required resources
minikube start 

# 2. Enable the Ingress Controller (Essential for the URL)
minikube addons enable ingress

# 3. Enter the k8s directory
cd k8s/

# 4. Deploy the 'banking-system' namespace
kubectl apply -f namespace.yml

# 5. Apply credentials (Secrets)
kubectl apply -f secrets.yml

# 6. Deploy the full stack
./apply-all.sh

# 7. Monitor until all pods are '1/1 Running'
kubectl get pods -n banking-system -w

# Start the Tunnel: Open a new terminal tab and keep it running:
minikube tunnel

# Configure Hosts: Ensure your Mac's /etc/hosts contains:
127.0.0.1 api.banking.internal

# Enable Database Access (Port Forwarding)
kubectl port-forward pod/banking-postgres-0 5432:5432 -n banking-system

# Deletes the full BankDistributedSystem Kubernetes configuration in reverse order.
./stop.sh