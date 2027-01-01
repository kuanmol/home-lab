# Anime Tracker – Architecture

Anime Tracker is a self-hosted anime library management application with AI-powered recommendation capabilities.

The project has evolved from a standalone Spring Boot application into a Kubernetes-hosted application with local GPU-accelerated AI inference.

## Infrastructure

| Component | Technology |
|---|---|
| Kubernetes | Kind + nvkind |
| GitOps | Argo CD |
| Ingress Controller | Traefik |
| GPU Management | NVIDIA GPU Operator |
| AI Inference | Ollama |
| AI Model | Qwen 3.5 4B |
| GPU | NVIDIA RTX 3050 (6 GB VRAM) |
| Host OS | CachyOS Linux |

## Architecture

```text
                  Web Browser
                       |
                       v
                Traefik Ingress
                       |
              +--------+--------+
              |                 |
              v                 v
         Anime Tracker        Argo CD
              |               Dashboard
              v
       Spring Boot API
              |
       +------+------+
       |             |
       v             v
   Anime Library   Ollama Service
                       |
                       v
                   Ollama Pod
                       |
                       v
                   Qwen 3.5 4B
                       |
                       v
                 NVIDIA GPU
```

## Kubernetes Components

The local Kind cluster runs:

- **Argo CD:** GitOps deployment management.
- **Traefik:** Routes HTTP/HTTPS traffic to Anime Tracker and Argo CD.
- **NVIDIA GPU Operator:** Enables GPU scheduling and device management.
- **Anime Tracker:** Spring Boot application and web frontend.
- **Ollama:** Hosts the local LLM and handles inference.

## GitOps

All Kubernetes deployments are managed through Argo CD using Helm charts stored in Git.

```text
GitHub Repository
       |
       v
  Argo CD Root App
       |
       v
  Child Applications
       |
       v
    Helm Charts
       |
       v
 Kubernetes Cluster
```

Automated synchronization and self-healing keep the cluster aligned with the Git repository.

## GPU Integration

The NVIDIA RTX 3050 is exposed to the Kind worker node using nvkind.

The NVIDIA GPU Operator manages Kubernetes GPU resources and device discovery.

Ollama requests one GPU:

```yaml
resources:
  limits:
    nvidia.com/gpu: 1
```

GPU inference has been verified successfully with Qwen 3.5 4B.

## AI Integration

Ollama runs independently from the Anime Tracker application and is exposed internally through a Kubernetes ClusterIP Service.

```text
Anime Tracker
      |
      v
Ollama Service
      |
      v
Ollama Pod
      |
      v
Qwen 3.5 4B
      |
      v
NVIDIA RTX 3050
```

Model files are stored in a PersistentVolumeClaim, keeping them separate from application containers.

## Ingress

Traefik provides centralized routing for the cluster:

| Application | Hostname |
|---|---|
| Anime Tracker | anime.local |
| Argo CD | argocd.local |

Both applications are accessible through Traefik using the KIND host port mappings.

## Current Status

- [x] Local GPU-enabled Kind cluster
- [x] NVIDIA GPU Operator
- [x] Argo CD GitOps
- [x] Traefik Ingress
- [x] Anime Tracker deployment
- [x] Argo CD dashboard through Traefik
- [x] Ollama deployment with persistent storage
- [x] Qwen 3.5 4B GPU inference
- [x] AI recommendation integration

**Goal:** Run and manage a complete, locally hosted, GPU-accelerated AI application stack using Kubernetes and GitOps.