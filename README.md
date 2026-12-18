# Anime Tracker – System Architecture & Technical Documentation

**Project:** Anime Tracker  
**Infrastructure:** Kubernetes (Kind), Docker, NVIDIA GPU Operator  
**GitOps:** ArgoCD  
**AI Engine:** Ollama  
**AI Model:** Qwen 3.5 4B  
**Hardware:** NVIDIA GeForce RTX 3050 Laptop GPU (6 GB VRAM)  
**Environment:** Local Kubernetes cluster running on CachyOS Linux

---

# 1. Project Overview

Anime Tracker is a self-hosted anime library management and AI-powered recommendation application.

The application combines a Spring Boot backend, a web-based frontend, AniList metadata integration, and a locally hosted Large Language Model (LLM).

The infrastructure runs on a local Kubernetes cluster created using Kind. ArgoCD manages application deployments through GitOps, while the NVIDIA GPU Operator enables GPU workloads inside Kubernetes.

Ollama serves the AI model and uses the host NVIDIA GPU to perform inference.

### Main objectives

- Manage a personal anime library.
- Import anime information from AniList.
- Store and use anime metadata for recommendation analysis.
- Generate AI-powered anime recommendations.
- Run the LLM locally without depending on external AI APIs.
- Use NVIDIA GPU acceleration for model inference.
- Manage Kubernetes infrastructure and application deployments through GitOps.
- Persist AI model files independently of application containers.

# 2. High-Level Architecture

The system consists of four main layers:

1. Application layer
2. AI inference layer
3. Kubernetes infrastructure layer
4. Host hardware and container runtime layer

### Architecture diagram

```text
                    USER
                     |
                     v
              Web Browser
                     |
                     v
              Traefik Ingress
                     |
                     v
          Anime Tracker Kubernetes
                  Service
                     |
                     v
            Anime Tracker Pod
                     |
              Spring Boot API
                     |
          +----------+-----------+
          |                      |
          v                      v
     Anime Library          OllamaClient
          |                      |
          |                      v
          |              Kubernetes Service
          |                 ollama:11434
          |                      |
          |                      v
          |                Ollama Pod
          |                      |
          |                 Qwen 3.5 4B
          |                      |
          |                      v
          |                NVIDIA GPU
          |                      |
          |                      v
          |              RTX 3050 Laptop GPU
          |
          v
      AniList Metadata
```

The application communicates with Ollama over an internal Kubernetes Service. The model is executed locally using GPU acceleration.

# 3. Host Infrastructure

The Kubernetes environment runs locally on a Linux laptop.

### Host specifications

| Component | Configuration |
|---|---|
| Operating System | CachyOS Linux |
| Container Runtime | Docker Engine |
| Kubernetes | Kind |
| GPU | NVIDIA GeForce RTX 3050 Laptop |
| GPU Memory | 6 GB |
| NVIDIA Driver | 620.85.02 |
| NVIDIA Container Toolkit | 1.20.2 |
| GPU Cluster Integration | nvkind |

### Container runtime configuration

The NVIDIA Container Toolkit allows Docker containers to access the host GPU.

The Docker runtime was configured to use NVIDIA support, with CDI enabled.

This allows GPU devices to be exposed to Kubernetes workloads through the Kind node containers.

### Kind cluster

The cluster is named:

`anime-tracker`

It contains two nodes:

| Node | Role | GPU |
|---|---|---|
| anime-tracker-control-plane | Control Plane | No |
| anime-tracker-worker | Worker | RTX 3050 |

The worker node receives the NVIDIA GPU through nvkind.

The cluster also uses port mappings for HTTP and HTTPS ingress traffic.

# 4. Kubernetes Architecture

Kind provides the Kubernetes environment.

The cluster hosts:

- ArgoCD
- Traefik
- NVIDIA GPU Operator
- Anime Tracker
- Ollama

### Main Kubernetes components

| Component | Responsibility |
|---|---|
| Kind | Local Kubernetes cluster |
| ArgoCD | GitOps deployment management |
| Traefik | Ingress and HTTP routing |
| NVIDIA GPU Operator | GPU workload enablement |
| Anime Tracker | Application workload |
| Ollama | Local LLM inference server |

### Namespace organization

The current applications are deployed primarily in the `default` namespace.

ArgoCD runs in the `argocd` namespace.

The NVIDIA GPU Operator runs in the `gpu-operator` namespace.

# 5. GitOps Architecture

ArgoCD manages the Kubernetes resources using the Git repository as the source of truth.

Repository:

`https://github.com/kuanmol/home-lab`

### Repository structure

```text
home-lab/
│
├── helm/
│   │
│   ├── argocd/
│   │   ├── root-app.yaml
│   │   │
│   │   └── applications/
│   │       ├── anime-tracker.yaml
│   │       ├── gpu-operator.yaml
│   │       ├── traefik.yaml
│   │       └── ollama.yaml
│   │
│   ├── anime-tracker/
│   │   ├── Chart.yaml
│   │   ├── values.yaml
│   │   └── templates/
│   │       ├── deployment.yaml
│   │       ├── service.yaml
│   │       └── ingress.yaml
│   │
│   ├── ollama/
│   │   ├── Chart.yaml
│   │   ├── values.yaml
│   │   └── templates/
│   │       ├── deployment.yaml
│   │       ├── service.yaml
│   │       ├── pvc.yaml
│   │       └── model-pull.yaml
│   │
│   └── traefik/
│       ├── Chart.yaml
│       ├── values.yaml
│       └── templates/
│
└── docs/
    └── ARCHITECTURE.md
```

### Root Application

The root ArgoCD application watches:

`helm/argocd/applications`

It automatically discovers the child Application manifests.

Each child application manages its own deployment.

### Deployment workflow

```text
Developer
    |
    v
Git Commit
    |
    v
Git Push
    |
    v
GitHub Repository
    |
    v
ArgoCD Root Application
    |
    v
Child ArgoCD Applications
    |
    v
Helm Charts
    |
    v
Kubernetes Resources
    |
    v
Running Applications
```

Automated synchronization and self-healing are enabled.

This means changes pushed to Git are automatically reconciled by ArgoCD.

The Git repository remains the source of truth for the declared infrastructure.

# 6. NVIDIA GPU Architecture

The NVIDIA GPU Operator provides Kubernetes integration for the host GPU.

The host NVIDIA driver and container toolkit are managed outside the cluster, so the GPU Operator's driver and toolkit installation are disabled.

### GPU Operator responsibilities

- NVIDIA device plugin
- GPU feature discovery
- Node feature discovery
- GPU resource advertisement
- GPU validation
- DCGM exporter
- CDI integration

### GPU resource allocation

The worker node advertises:

```yaml
nvidia.com/gpu: 1
```

The Ollama Deployment requests the GPU through its resource limits:

```yaml
resources:
  limits:
    nvidia.com/gpu: 1
```

Kubernetes schedules the GPU workload on a node with an available NVIDIA GPU.

The GPU is allocated to the Ollama container.

### GPU validation

GPU availability was verified through:

- NVIDIA GPU Operator ClusterPolicy status.
- Kubernetes node allocatable resources.
- A dedicated GPU test Pod.
- Ollama startup logs.
- Actual model inference.

Ollama successfully detected the RTX 3050 and CUDA compute capability 8.6.

During inference, GPU utilization reached approximately 95%, with approximately 3.75 GB of VRAM in use.

# 7. Ollama Architecture

Ollama runs as a Kubernetes Deployment.

It exposes its HTTP API through a ClusterIP Service.

### Deployment configuration

| Setting | Value |
|---|---|
| Image | ollama/ollama:latest |
| Replicas | 1 |
| Container Port | 11434 |
| Service | ollama |
| Service Port | 11434 |
| CPU Request | 500m |
| Memory Request | 2Gi |
| Memory Limit | 6Gi |
| GPU Limit | 1 |
| Model | qwen3.5:4b |

### Internal service endpoint

```text
http://ollama:11434
```

Because Anime Tracker and Ollama are deployed in the same namespace, Anime Tracker can communicate with Ollama using Kubernetes DNS.

No public ingress is required for the Ollama API.

### Model configuration

The model used by the application is:

```text
qwen3.5:4b
```

The model is downloaded using the Ollama CLI.

The model-pull process runs as a separate Kubernetes Job.

The Job:

1. Waits for the Ollama API to become available.
2. Connects to the Ollama Service.
3. Executes `ollama pull qwen3.5:4b`.
4. Downloads the model into Ollama's persistent storage.
5. Completes after the download succeeds.

The Job does not require a GPU because it only initiates the model download. Inference is handled by the Ollama server.

# 8. Persistent Storage Architecture

Ollama requires persistent storage because model files are several gigabytes in size.

A PersistentVolumeClaim is configured for Ollama.

### Storage configuration

| Setting | Value |
|---|---|
| PVC Name | ollama-data |
| Storage Size | 10Gi |
| Access Mode | ReadWriteOnce |
| Storage Class | standard |
| Container Mount | /root/.ollama |

### Storage flow

```text
Ollama Container
       |
       v
/root/.ollama
       |
       v
Volume Mount
       |
       v
ollama-data PVC
       |
       v
Kind Persistent Storage
       |
       v
Host Machine Disk
```

The downloaded model is stored under:

```text
/root/.ollama/models
```

The model is not stored in the Anime Tracker container or Docker image.

It is stored separately using the Ollama PVC.

Deleting or recreating the Ollama Pod does not normally delete the PVC or its contents.

However, deleting the PVC or destroying the Kind cluster can result in data loss, depending on the storage provisioner's reclaim behavior.

# 9. Anime Tracker Application Architecture

Anime Tracker uses Spring Boot as its backend and HTML, CSS, and JavaScript for its frontend.

### Application capabilities

- Anime library management
- AniList integration
- Anime import and export
- Anime metadata processing
- Anime search
- Status filtering
- Add, edit, and delete operations
- Dashboard statistics
- AI-powered recommendations

### Application technology

| Component | Technology |
|---|---|
| Backend | Java / Spring Boot |
| Frontend | HTML, CSS, JavaScript |
| Metadata Source | AniList GraphQL API |
| AI Client | Spring RestClient |
| AI Server | Ollama |
| Model | Qwen 3.5 4B |
| Container Orchestration | Kubernetes |
| Deployment | Helm and ArgoCD |

### AniList integration

The application uses AniList GraphQL to retrieve personal anime library information.

The integration supports JSON and CSV exports.

The previously imported library contains approximately 580 anime records.

Metadata is used as input for recommendation analysis.

### AI recommendation workflow

```text
User Requests Recommendations
              |
              v
      Anime Tracker API
              |
              v
       Recommendation Service
              |
              v
       Build AI Prompt
              |
              v
          OllamaClient
              |
              v
       Spring RestClient
              |
              v
       POST /api/chat
              |
              v
         Ollama Server
              |
              v
          Qwen 3.5 4B
              |
              v
        NVIDIA GPU Inference
              |
              v
       Generated AI Response
              |
              v
        Anime Tracker API
              |
              v
         Frontend UI
```

The application communicates with Ollama through the `/api/chat` endpoint.

The request includes:

- Model name
- User prompt
- Chat messages
- Non-streaming response configuration
- Inference options

The response is extracted from the returned message content.

### Ollama application configuration

The application uses environment-based configuration:

```properties
ollama.base-url=${OLLAMA_BASE_URL:http://localhost:11434}
ollama.model=${OLLAMA_MODEL:qwen3.5:4b}
```

The Kubernetes Deployment overrides the default URL:

```yaml
env:
  - name: OLLAMA_BASE_URL
    value: "http://ollama:11434"

  - name: OLLAMA_MODEL
    value: "qwen3.5:4b"
```

This allows the same application configuration to work in both local development and Kubernetes.

Local development can continue using `localhost:11434`, while Kubernetes uses the internal Ollama Service.

# 10. Network Architecture

Traefik handles external HTTP traffic to the application.

The Anime Tracker application is exposed through its Kubernetes Service and Ingress.

Ollama is accessible internally through its ClusterIP Service.

### Network paths

**User traffic:**

```text
Browser
   |
   v
Host Port 80
   |
   v
Traefik Ingress
   |
   v
Anime Tracker Service
   |
   v
Anime Tracker Pod
```

**AI traffic:**

```text
Anime Tracker Pod
   |
   v
ollama:11434
   |
   v
Ollama Service
   |
   v
Ollama Pod
```

Keeping Ollama internal avoids unnecessarily exposing the inference API outside the Kubernetes cluster.

# 11. Deployment and Validation

### Helm validation

Before pushing chart changes:

```bash
helm lint helm/anime-tracker
helm template anime-tracker helm/anime-tracker

helm lint helm/ollama
helm template ollama helm/ollama
```

### Kubernetes verification

Check applications:

```bash
kubectl get applications -n argocd
```

Check workloads:

```bash
kubectl get pods -A
```

Check services:

```bash
kubectl get services
```

Check persistent storage:

```bash
kubectl get pvc
```

Check GPU allocation:

```bash
kubectl get nodes \
  -o custom-columns=NAME:.metadata.name,GPU:.status.allocatable.nvidia\\.com/gpu
```

Check Ollama models:

```bash
kubectl exec deploy/ollama -- ollama list
```

Check Ollama logs:

```bash
kubectl logs deploy/ollama
```

Check model inference:

```bash
kubectl exec deploy/ollama -- \
  ollama run qwen3.5:4b "Explain Kubernetes in three sentences."
```

Monitor GPU utilization on the host:

```bash
watch -n 1 nvidia-smi
```

# 12. Current Project Status

| Component | Status |
|---|---|
| Anime Tracker application | Completed |
| AniList integration | Implemented |
| Anime metadata processing | Implemented |
| Local Kind cluster | Operational |
| NVIDIA GPU passthrough | Verified |
| NVIDIA GPU Operator | Healthy |
| ArgoCD GitOps | Operational |
| Traefik ingress | Operational |
| Ollama Deployment | Operational |
| Ollama persistent storage | Bound |
| Qwen 3.5 4B model | Downloaded |
| GPU inference | Verified |
| Anime Tracker–Ollama integration | Working |
| AI recommendations | Successfully tested |

# 13. Important Design Decisions

### Why Ollama runs separately

Ollama is deployed independently of Anime Tracker.

This provides separation between application logic and AI inference.

Benefits:

- Anime Tracker does not need GPU-specific dependencies.
- The model can be changed without rebuilding the application image.
- Ollama can be upgraded independently.
- Multiple applications could potentially use the same Ollama Service.

### Why the model is stored in a PVC

The model is approximately 3.3 GB.

Including it in the application Docker image would make application images unnecessarily large.

Persistent storage allows the model to survive normal Pod restarts and avoids repeated downloads.

### Why ArgoCD manages deployments

GitOps makes infrastructure changes reviewable and reproducible.

Helm values define configurable settings, while templates define Kubernetes resources.

ArgoCD reconciles the cluster with the Git repository.

### Why Ollama is not exposed through Ingress

The application only requires internal access to the inference API.

Using a ClusterIP Service avoids exposing the Ollama API unnecessarily.

# 14. Current Limitations and Future Improvements

The current environment is a local development and homelab deployment, not a production deployment.

Potential improvements:

1. **Database persistence:** Replace the application's temporary in-memory anime storage with PostgreSQL.
2. **Model optimization:** Tune context length, concurrency, GPU memory utilization, and inference parameters for the 6 GB VRAM limit.
3. **Recommendation quality:** Improve prompts and evaluate recommendation accuracy.
4. **Monitoring:** Add GPU, Ollama, and application metrics to Prometheus and Grafana.
5. **Resource management:** Tune CPU and memory requests and limits based on observed usage.
6. **Backup strategy:** Back up the Ollama PVC and application data.
7. **Security:** Add appropriate authentication and network restrictions for application APIs.
8. **Model lifecycle:** Improve model upgrades and model-pull Job management.
9. **High availability:** Evaluate storage and inference architecture before considering multiple Ollama replicas.

# 15. Final Architecture Summary

Anime Tracker is a locally hosted, GPU-accelerated AI application running on Kubernetes.

The Spring Boot application manages anime library operations and communicates with a dedicated Ollama inference service.

Ollama hosts Qwen 3.5 4B and performs inference using the host NVIDIA RTX 3050 GPU.

Kind provides the Kubernetes environment, NVIDIA GPU Operator enables GPU scheduling, Traefik handles application ingress, and ArgoCD manages infrastructure and application deployments through GitOps.

Persistent storage keeps downloaded model files separate from application containers.

The result is a self-hosted AI recommendation system that runs locally without relying on external LLM inference APIs.

**End state:**

- Application: Anime Tracker
- Orchestration: Kubernetes / Kind
- Deployment: Helm / ArgoCD
- Ingress: Traefik
- GPU: NVIDIA RTX 3050
- Inference Server: Ollama
- Model: Qwen 3.5 4B
- Model Storage: Kubernetes PVC
- AI Communication: Internal Kubernetes Service

The complete stack is operational and has successfully generated AI-powered anime recommendations using local GPU inference.
