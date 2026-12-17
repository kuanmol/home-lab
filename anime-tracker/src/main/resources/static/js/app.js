
const API_URL = "/api/anime";

let animeCollection = [];

const STATUS_LABELS = {
    WATCHING: "Watching",
    COMPLETED: "Completed",
    PLAN_TO_WATCH: "Plan to Watch",
    PAUSED: "Paused",
    DROPPED: "Dropped"
};

// Load anime from backend
async function loadAnime() {
    const list = document.getElementById("animeList");

    try {
        const response = await fetch(API_URL);

        if (!response.ok) {
            throw new Error("Failed to load anime");
        }

        animeCollection = await response.json();

        updateStats();
        renderAnime();

    } catch (error) {
        list.innerHTML = `
            <div class="empty-message">
                <h3>Unable to connect to server</h3>
                <p>Please check your connection and try again.</p>
                <button onclick="loadAnime()">Retry</button>
            </div>
        `;

        console.error(error);
    }
}

// Update dashboard statistics
function updateStats() {
    const count = status =>
        animeCollection.filter(a => a.status === status).length;

    document.getElementById("totalCount").textContent =
        animeCollection.length;

    document.getElementById("watchingCount").textContent =
        count("WATCHING");

    document.getElementById("completedCount").textContent =
        count("COMPLETED");

    document.getElementById("plannedCount").textContent =
        count("PLAN_TO_WATCH");

    const paused = document.getElementById("pausedCount");
    const dropped = document.getElementById("droppedCount");

    if (paused) paused.textContent = count("PAUSED");
    if (dropped) dropped.textContent = count("DROPPED");
}

// Render anime collection
function renderAnime() {
    const list = document.getElementById("animeList");

    const search = document.getElementById("searchInput")
        .value.trim().toLowerCase();

    const filter = document.getElementById("statusFilter").value;

    // Actual empty database
    if (animeCollection.length === 0) {
        list.innerHTML = `
            <div class="empty-message">
                <span>🍥</span>
                <h3>Your collection is empty!</h3>
                <p>Import your anime library or add your first anime.</p>
            </div>
        `;

        document.getElementById("resultCount").textContent =
            "0 anime in your collection";

        return;
    }

    const filteredAnime = animeCollection.filter(anime => {
        const matchesSearch =
            (anime.title || "").toLowerCase().includes(search) ||
            (anime.genre || "").toLowerCase().includes(search);

        const matchesStatus =
            filter === "ALL" || anime.status === filter;

        return matchesSearch && matchesStatus;
    });

    document.getElementById("resultCount").textContent =
        `Showing ${filteredAnime.length} of ${animeCollection.length} anime`;

    if (filteredAnime.length === 0) {
        list.innerHTML = `
            <div class="empty-message">
                <span>🍥</span>
                <h3>No anime found</h3>
                <p>Try another search or change your filter.</p>
            </div>
        `;
        return;
    }

    list.innerHTML = filteredAnime.map(anime => `
        <article class="anime-card">

            <div class="card-top">
                <span class="anime-number">#${anime.id}</span>

                <span class="status-badge status-${escapeHTML(
                    String(anime.status || "").toLowerCase()
                )}">
                    ${escapeHTML(
                        STATUS_LABELS[anime.status] || anime.status
                    )}
                </span>
            </div>

            <h3>${escapeHTML(anime.title)}</h3>

            <p class="genre">${escapeHTML(anime.genre)}</p>

            <div class="card-details">
                <div>
                    <span>EPISODES</span>
                    <strong>${anime.episodes}</strong>
                </div>

                <div>
                    <span>YOUR RATING</span>
                    <strong class="rating">
                        ★ ${Number(anime.rating).toFixed(1)}
                    </strong>
                </div>
            </div>

            <div class="card-actions">
                <button onclick="editAnime(${anime.id})">
                    ✎ Edit
                </button>

                <button class="delete-btn"
                        onclick="deleteAnime(${anime.id})">
                    ⌫ Delete
                </button>
            </div>

        </article>
    `).join("");
}

// Prevent HTML injection
function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}

// Open add anime modal
function openModal() {
    document.getElementById("animeForm").reset();

    document.getElementById("animeId").value = "";

    document.getElementById("modalTitle").textContent =
        "Add New Anime";

    document.getElementById("animeModal").classList.add("show");
}

// Close modal
function closeModal() {
    document.getElementById("animeModal").classList.remove("show");
}

// Edit anime
function editAnime(id) {
    const anime = animeCollection.find(a => a.id === id);

    if (!anime) return;

    document.getElementById("animeId").value = anime.id;
    document.getElementById("title").value = anime.title;
    document.getElementById("genre").value = anime.genre;
    document.getElementById("episodes").value = anime.episodes;
    document.getElementById("rating").value = anime.rating;
    document.getElementById("status").value = anime.status;

    document.getElementById("modalTitle").textContent =
        "Edit Anime";

    document.getElementById("animeModal").classList.add("show");
}

// Add or update anime
document.getElementById("animeForm").addEventListener(
    "submit",
    async event => {
        event.preventDefault();

        const id = document.getElementById("animeId").value;

        const anime = {
            title: document.getElementById("title").value.trim(),
            genre: document.getElementById("genre").value.trim(),
            episodes: Number(
                document.getElementById("episodes").value
            ),
            rating: Number(
                document.getElementById("rating").value
            ),
            status: document.getElementById("status").value
        };

        if (
            !anime.title ||
            !anime.genre ||
            anime.episodes < 0 ||
            anime.rating < 0 ||
            anime.rating > 10
        ) {
            alert("Please enter valid anime details.");
            return;
        }

        try {
            const response = await fetch(
                id ? `${API_URL}/${id}` : API_URL,
                {
                    method: id ? "PUT" : "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify(anime)
                }
            );

            if (!response.ok) {
                throw new Error("Unable to save anime");
            }

            closeModal();
            await loadAnime();

        } catch (error) {
            alert(error.message);
        }
    }
);

// Delete anime
async function deleteAnime(id) {
    if (!confirm("Are you sure you want to delete this anime?")) {
        return;
    }

    try {
        const response = await fetch(`${API_URL}/${id}`, {
            method: "DELETE"
        });

        if (!response.ok) {
            throw new Error("Unable to delete anime");
        }

        await loadAnime();

    } catch (error) {
        alert(error.message);
    }
}

// Import JSON and CSV
document.getElementById("importFile").addEventListener(
    "change",
    async event => {
        const file = event.target.files[0];

        if (!file) return;

        const extension = file.name.split(".").pop().toLowerCase();

        if (!["json", "csv"].includes(extension)) {
            alert("Please select a JSON or CSV file.");
            event.target.value = "";
            return;
        }

        const endpoint = extension === "json" ? "json" : "csv";

        const formData = new FormData();
        formData.append("file", file);

        try {
            const response = await fetch(
                `${API_URL}/import/${endpoint}`,
                {
                    method: "POST",
                    body: formData
                }
            );

            if (!response.ok) {
                const message = await response.text();
                throw new Error(message || "Import failed");
            }

            const result = await response.json();

            alert(
                `Import completed!\n\n` +
                `Total records: ${result.totalRecords}\n` +
                `Imported: ${result.imported}\n` +
                `Duplicates: ${result.duplicates}\n` +
                `Invalid: ${result.invalid}`
            );

            await loadAnime();

        } catch (error) {
            alert("Import failed: " + error.message);

        } finally {
            event.target.value = "";
        }
    }
);

// Search
document.getElementById("searchInput")
    .addEventListener("input", renderAnime);

// Status filter
document.getElementById("statusFilter")
    .addEventListener("change", renderAnime);

// Close modal when clicking outside
document.getElementById("animeModal").addEventListener(
    "click",
    event => {
        if (event.target.id === "animeModal") {
            closeModal();
        }
    }
);

// Escape key closes modal
document.addEventListener("keydown", event => {
    if (event.key === "Escape") {
        closeModal();
    }
});

// Fetch collection when website opens
loadAnime();


/* AI Recommendations */
const RECOMMENDATIONS_API_URL = "/api/recommendations";

const recommendationPrompt = document.getElementById("recommendationPrompt");
const recommendBtn = document.getElementById("recommendBtn");
const recommendationError = document.getElementById("recommendationError");
const recommendationLoading = document.getElementById("recommendationLoading");
const recommendationResults = document.getElementById("recommendationResults");
const recommendationOutput = document.getElementById("recommendationOutput");

function showRecommendationError(message) {
    recommendationError.textContent = message;
    recommendationError.hidden = false;
}

function setRecommendationLoading(isLoading) {
    recommendBtn.disabled = isLoading;
    recommendBtn.textContent = isLoading ? "Generating..." : "✨ Get Recommendations";
    recommendationLoading.hidden = !isLoading;
}

async function generateRecommendations() {
    const prompt = recommendationPrompt.value.trim();

    recommendationError.hidden = true;

    if (!prompt) {
        showRecommendationError("Please enter what kind of anime you would like recommended.");
        recommendationPrompt.focus();
        return;
    }

    recommendationResults.hidden = true;
    setRecommendationLoading(true);

    try {
        const response = await fetch(RECOMMENDATIONS_API_URL, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({ prompt })
        });

        if (!response.ok) {
            const message = await response.text();
            throw new Error(message || "Unable to generate recommendations.");
        }

        const result = await response.json();
        const recommendations = result.recommendations;

        if (typeof recommendations !== "string" || !recommendations.trim()) {
            throw new Error("The AI returned an empty recommendation response. Please try again.");
        }

        // Normalize escaped Markdown punctuation sometimes returned by the model,
        // then convert Markdown to HTML and sanitize it before inserting it.
        const normalizedRecommendations = recommendations.replace(
            /\\([\\`*_{}\[\]()#+\-.!>])/g,
            "$1"
        );

        if (window.marked && window.DOMPurify) {
            const renderedHtml = window.marked.parse(
                normalizedRecommendations,
                { gfm: true, breaks: false }
            );

            recommendationOutput.innerHTML =
                window.DOMPurify.sanitize(renderedHtml);
        } else {
            // Safe fallback if the CDN libraries are unavailable.
            recommendationOutput.textContent = recommendations;
            showRecommendationError(
                "Markdown libraries could not be loaded. Showing plain text instead."
            );
        }

        recommendationResults.hidden = false;
    } catch (error) {
        showRecommendationError(error.message || "Something went wrong while generating recommendations.");
        console.error("Recommendation request failed:", error);
    } finally {
        setRecommendationLoading(false);
    }
}

recommendBtn.addEventListener("click", generateRecommendations);

recommendationPrompt.addEventListener("keydown", event => {
    if ((event.ctrlKey || event.metaKey) && event.key === "Enter") {
        generateRecommendations();
    }
});

// Load and display the preference profile on demand.
const toggleProfileBtn = document.getElementById("toggleProfileBtn");
const closeProfileBtn = document.getElementById("closeProfileBtn");
const preferenceProfile = document.getElementById("preferenceProfile");
const preferenceSummary = document.getElementById("preferenceSummary");

function renderPreferenceItems(elementId, items) {
    const list = document.getElementById(elementId);

    if (!Array.isArray(items) || items.length === 0) {
        list.innerHTML = '<li>No preference data available.</li>';
        return;
    }

    list.innerHTML = items.slice(0, 8).map(item => `
        <li>
            <span>${escapeHTML(item.name)}</span>
            <span>${Number(item.count) || 0}</span>
        </li>
    `).join("");
}

async function loadPreferenceProfile() {
    toggleProfileBtn.disabled = true;
    toggleProfileBtn.textContent = "Loading...";

    try {
        const response = await fetch(`${RECOMMENDATIONS_API_URL}/preferences`);

        if (!response.ok) {
            throw new Error("Unable to load your taste profile.");
        }

        const profile = await response.json();

        const stats = [
            ["Total", profile.totalAnime],
            ["Analyzed", profile.analyzedAnime],
            ["Liked", profile.likedAnime],
            ["Neutral", profile.neutralAnime],
            ["Disliked", profile.dislikedAnime]
        ];

        preferenceSummary.innerHTML = stats.map(([label, value]) => `
            <div class="preference-stat">
                <span>${label}</span>
                <strong>${Number(value) || 0}</strong>
            </div>
        `).join("");

        renderPreferenceItems("likedGenresList", profile.likedGenres);
        renderPreferenceItems("likedTagsList", profile.likedTags);

        preferenceProfile.hidden = false;
        preferenceProfile.scrollIntoView({ behavior: "smooth", block: "nearest" });
    } catch (error) {
        showRecommendationError(error.message);
    } finally {
        toggleProfileBtn.disabled = false;
        toggleProfileBtn.textContent = "View Taste Profile";
    }
}

toggleProfileBtn.addEventListener("click", loadPreferenceProfile);
closeProfileBtn.addEventListener("click", () => {
    preferenceProfile.hidden = true;
});