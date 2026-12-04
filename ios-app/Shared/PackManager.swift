import Foundation
import Combine

// MARK: - CONFIGURATION TOKENS (Grok Audit Markers)
struct AppConfig {
    // 1. Replace with your Apple Developer App Group ID (e.g., "group.com.1hgtv.boosterkeys")
    static let appGroupID = "REPLACE_WITH_YOUR_APP_GROUP_ID"
    
    // 2. Replace with your GitHub Raw folder URL (e.g., "https://githubusercontent.com")
    static let otaBaseURL = "https://raw.githubusercontent.com/1HGtv/BoosterKeys/refs/heads/main/ota-packs/"
    
    // 3. Optional: Replace with a webhook URL if you enable anonymous word suggestions later
    static let anonymousWordWebhookURL = "REPLACE_WITH_YOUR_WEBHOOK_URL_OR_LEAVE_EMPTY"
}

// MARK: - DATA MODELS
struct PackManifest: Codable {
    let manifestVersion: Int
    let lastUpdated: String
    let packs: [WordPack]
    
    enum CodingKeys: String, CodingKey {
        case manifestVersion = "manifest_version"
        case lastUpdated = "last_updated"
        case packs
    }
}

struct WordPack: Codable, Identifiable, Equatable {
    let id: String
    let name: String
    let category: String
    let description: String
    let version: Int
    let file: String
    let defaultEnabled: Bool
    let isCustomSlot: Bool
    
    enum CodingKeys: String, CodingKey {
        case id, name, category, description, version, file
        case defaultEnabled = "default_enabled"
        case isCustomSlot = "is_custom_slot"
    }
}

struct WordFileContent: Codable {
    let packId: String
    let words: [String]
    
    enum CodingKeys: String, CodingKey {
        case packId = "pack_id"
        case words
    }
}

// MARK: - PACK MANAGER (Hybrid Local + OTA Engine)
class PackManager: ObservableObject {
    static let shared = PackManager()
    
    @Published var allPacks: [WordPack] = []
    @Published var enabledPackIDs: Set<String> = []
    @Published var customWordsByPack: [String: [String]] = [:]
    @Published var isSyncing: Bool = false
    @Published var lastSyncStatus: String = "Up to date"
    
    private let sharedDefaults: UserDefaults?
    private let fileManager = FileManager.default
    
    private var sharedContainerURL: URL? {
        fileManager.containerURL(forSecurityApplicationGroupIdentifier: AppConfig.appGroupID)
    }
    
    init() {
        self.sharedDefaults = UserDefaults(suiteName: AppConfig.appGroupID)
        loadLocalState()
    }
    
    // 1. Load bundled or cached manifest immediately (0.0s offline start)
    func loadLocalState() {
        if let savedEnabled = sharedDefaults?.array(forKey: "enabledPackIDs") as? [String] {
            self.enabledPackIDs = Set(savedEnabled)
        }
        
        if let savedCustomData = sharedDefaults?.data(forKey: "customWordsByPack"),
           let decodedCustom = try? JSONDecoder().decode([String: [String]].self, from: savedCustomData) {
            self.customWordsByPack = decodedCustom
        }
        
        // Check Shared Container first for OTA-updated manifest, fallback to App Bundle
        if let containerURL = sharedContainerURL {
            let cachedManifestURL = containerURL.appendingPathComponent("manifest.json")
            if let data = try? Data(contentsOf: cachedManifestURL),
               let manifest = try? JSONDecoder().decode(PackManifest.self, from: data) {
                self.allPacks = manifest.packs
                initializeDefaultsIfFirstLaunch()
                return
            }
        }
        
        // Fallback to bundled manifest.json
        if let bundleURL = Bundle.main.url(forResource: "manifest", withExtension: "json"),
           let data = try? Data(contentsOf: bundleURL),
           let manifest = try? JSONDecoder().decode(PackManifest.self, from: data) {
            self.allPacks = manifest.packs
            initializeDefaultsIfFirstLaunch()
        }
    }
    
    private func initializeDefaultsIfFirstLaunch() {
        let hasLaunched = sharedDefaults?.bool(forKey: "hasLaunchedBefore") ?? false
        if !hasLaunched {
            let defaults = allPacks.filter { $0.defaultEnabled }.map { $0.id }
            self.enabledPackIDs = Set(defaults)
            saveToggleState()
            sharedDefaults?.set(true, forKey: "hasLaunchedBefore")
        }
    }
    
    // 2. Toggle Pack On/Off
    func togglePack(_ packID: String) {
        if enabledPackIDs.contains(packID) {
            enabledPackIDs.remove(packID)
        } else {
            enabledPackIDs.insert(packID)
        }
        saveToggleState()
    }
    
    private func saveToggleState() {
        sharedDefaults?.set(Array(enabledPackIDs), forKey: "enabledPackIDs")
    }
    
    // 3. Add or Remove Custom Words inside any Custom Loadout slot
    func addCustomWord(_ word: String, toPack packID: String) {
        let cleaned = word.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleaned.isEmpty else { return }
        
        var current = customWordsByPack[packID] ?? []
        if !current.contains(where: { $0.caseInsensitiveCompare(cleaned) == .orderedSame }) {
            current.append(cleaned)
            customWordsByPack[packID] = current
            saveCustomWords()
        }
    }
    
    func removeCustomWord(_ word: String, fromPack packID: String) {
        guard var current = customWordsByPack[packID] else { return }
        current.removeAll { $0 == word }
        customWordsByPack[packID] = current
        saveCustomWords()
    }
    
    private func saveCustomWords() {
        if let encoded = try? JSONEncoder().encode(customWordsByPack) {
            sharedDefaults?.set(encoded, forKey: "customWordsByPack")
        }
    }
    
    // 4. Get Combined Active WordDeck for the Keyboard Extension
    func getActiveWordDeck() -> [String] {
        var activeWords = Set<String>()
        
        for pack in allPacks where enabledPackIDs.contains(pack.id) {
            if pack.isCustomSlot {
                let customs = customWordsByPack[pack.id] ?? []
                customs.forEach { activeWords.insert($0) }
            } else {
                let packWords = loadWordsForPack(pack)
                packWords.forEach { activeWords.insert($0) }
            }
        }
        
        return Array(activeWords).sorted()
    }
    
    func loadWordsForPack(_ pack: WordPack) -> [String] {
        if pack.isCustomSlot {
            return customWordsByPack[pack.id] ?? []
        }
        
        // Check OTA cache first
        if let containerURL = sharedContainerURL {
            let cachedFileURL = containerURL.appendingPathComponent(pack.file)
            if let data = try? Data(contentsOf: cachedFileURL),
               let content = try? JSONDecoder().decode(WordFileContent.self, from: data) {
                return content.words
            }
        }
        
        // Fallback to App Bundle
        let fileNameWithoutExt = (pack.file as NSString).deletingPathExtension
        if let bundleURL = Bundle.main.url(forResource: fileNameWithoutExt, withExtension: "json"),
           let data = try? Data(contentsOf: bundleURL),
           let content = try? JSONDecoder().decode(WordFileContent.self, from: data) {
            return content.words
        }
        
        return []
    }
    
    // 5. Background OTA Update Check
    func checkForOTAUpdates() {
        guard !AppConfig.otaBaseURL.contains("REPLACE_WITH"),
              let manifestURL = URL(string: AppConfig.otaBaseURL + "manifest.json") else {
            return
        }
        
        DispatchQueue.main.async { self.isSyncing = true }
        
        URLSession.shared.dataTask(with: manifestURL) { [weak self] data, _, error in
            guard let self = self, let data = data, error == nil,
                  let remoteManifest = try? JSONDecoder().decode(PackManifest.self, from: data) else {
                DispatchQueue.main.async {
                    self?.isSyncing = false
                    self?.lastSyncStatus = "Offline mode"
                }
                return
            }
            
            let localVersions = Dictionary(uniqueKeysWithValues: self.allPacks.map { ($0.id, $0.version) })
            
            for remotePack in remoteManifest.packs where !remotePack.isCustomSlot {
                let currentVer = localVersions[remotePack.id] ?? 0
                if remotePack.version > currentVer {
                    self.downloadPackFile(remotePack.file)
                }
            }
            
            // Save updated manifest to Shared Container
            if let containerURL = self.sharedContainerURL {
                let destURL = containerURL.appendingPathComponent("manifest.json")
                try? data.write(to: destURL)
            }
            
            DispatchQueue.main.async {
                self.allPacks = remoteManifest.packs
                self.isSyncing = false
                self.lastSyncStatus = "Synced (\(remoteManifest.lastUpdated))"
            }
        }.resume()
    }
    
    private func downloadPackFile(_ fileName: String) {
        guard let fileURL = URL(string: AppConfig.otaBaseURL + fileName),
              let containerURL = sharedContainerURL else { return }
        
        URLSession.shared.dataTask(with: fileURL) { data, _, error in
            guard let data = data, error == nil else { return }
            let destURL = containerURL.appendingPathComponent(fileName)
            try? data.write(to: destURL)
        }.resume()
    }
}
