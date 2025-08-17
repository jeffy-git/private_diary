import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.AttributeSet;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;
import javax.imageio.ImageIO;
import javax.swing.text.DefaultStyledDocument;

public class PrivateDiarySystem extends JFrame {
    private JTextPane entryTextArea;
    private JTextField headingField;
    private JList<DiaryEntry> entryList;
    private DefaultListModel<DiaryEntry> listModel;
    private JLabel dateLabel, userLabel;
    private JTextField searchField;
    private JButton saveButton, deleteButton, lockButton, readButton, updateButton;
    private JButton addImageButton, removeImageButton;
    private JSlider fontSizeSlider;
    private JPanel imagePanel;
    private JScrollPane imageScrollPane;
    private boolean isLocked = false;
    private String userPassword = "";
    private String userName = "";
    private List<DiaryEntry> entries;
    private DiaryEntry currentEntry;
    private final String DATA_FILE = "diary_data.encrypted";
    private final String USER_FILE = "user_data.encrypted";
    private boolean hasUnsavedChanges = false;
    
    // Formatting state variables
    private boolean isBoldMode = false;
    private boolean isItalicMode = false;
    private Color currentTextColor = Color.WHITE;
    private JToggleButton boldButton, italicButton;
    private JButton colorButton;
    
    // Encryption components
    private SecretKey secretKey;
    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";

    private void createHardcodedUser() {
        String username = "jeffy";
        String password = "jeffy123";
        saveUserData(username, password);
    }

    public PrivateDiarySystem() {
        entries = new ArrayList<>();
        initializeEncryption();
        
        // Create hardcoded user if user file doesn't exist
        File userFile = new File(USER_FILE);
        if (!userFile.exists()) {
            createHardcodedUser();
        }
        
        initializeGUI();
        loadData();
        
        // Auto-save timer
        Timer autoSaveTimer = new Timer(30000, e -> {
            if (!isLocked && currentEntry != null) {
                saveCurrentEntry();
            }
        });
        autoSaveTimer.start();
        
        // Add window closing listener
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (hasUnsavedChanges) {
                    int result = showConfirmDialog(
                        PrivateDiarySystem.this,
                        "You have unsaved changes. Do you want to save before closing?",
                        "Unsaved Changes",
                        JOptionPane.YES_NO_CANCEL_OPTION
                    );
                    if (result == JOptionPane.YES_OPTION) {
                        saveCurrentEntry();
                    } else if (result == JOptionPane.CANCEL_OPTION) {
                        return;
                    }
                }
                System.exit(0);
            }
        });
    }
    
    private void initializeEncryption() {
        try {
            KeyGenerator keyGen = KeyGenerator.getInstance(ALGORITHM);
            keyGen.init(256);
            secretKey = keyGen.generateKey();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void initializeGUI() {
        setTitle("Private Diary System");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        // Create main panels
        JPanel leftPanel = createLeftPanel();
        JPanel rightPanel = createRightPanel();
        JPanel topPanel = createTopPanel();
        
        // Layout
        setLayout(new BorderLayout());
        add(topPanel, BorderLayout.NORTH);
        add(leftPanel, BorderLayout.WEST);
        add(rightPanel, BorderLayout.CENTER);
        
        // Apply dark theme
        applyDarkTheme();
        
        // Show login dialog
        showLoginDialog();
    }
    
    // Custom dialog methods with white text
    private int showConfirmDialog(Component parent, String message, String title, int optionType) {
        UIManager.put("OptionPane.messageForeground", Color.WHITE);
        UIManager.put("OptionPane.background", new Color(45, 45, 45));
        UIManager.put("Panel.background", new Color(45, 45, 45));
        return JOptionPane.showConfirmDialog(parent, message, title, optionType);
    }
    
    private void showMessageDialog(Component parent, String message) {
        UIManager.put("OptionPane.messageForeground", Color.WHITE);
        UIManager.put("OptionPane.background", new Color(45, 45, 45));
        UIManager.put("Panel.background", new Color(45, 45, 45));
        JOptionPane.showMessageDialog(parent, message);
    }
    
    private void showMessageDialog(Component parent, String message, String title, int messageType) {
        UIManager.put("OptionPane.messageForeground", Color.WHITE);
        UIManager.put("OptionPane.background", new Color(45, 45, 45));
        UIManager.put("Panel.background", new Color(45, 45, 45));
        JOptionPane.showMessageDialog(parent, message, title, messageType);
    }
    
    private String showInputDialog(Component parent, String message, String title, int messageType, Icon icon, Object[] options, Object initialValue) {
        UIManager.put("OptionPane.messageForeground", Color.WHITE);
        UIManager.put("OptionPane.background", new Color(45, 45, 45));
        UIManager.put("Panel.background", new Color(45, 45, 45));
        return (String) JOptionPane.showInputDialog(parent, message, title, messageType, icon, options, initialValue);
    }
    
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // Left side - Date and User
        JPanel leftSide = new JPanel(new FlowLayout(FlowLayout.LEFT));
        dateLabel = new JLabel();
        updateDateLabel();
        dateLabel.setFont(new Font("Arial", Font.BOLD, 16));
        
        userLabel = new JLabel();
        userLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        
        leftSide.add(dateLabel);
        leftSide.add(Box.createHorizontalStrut(20));
        leftSide.add(userLabel);
        
        // Center - Search panel
        JPanel searchPanel = new JPanel(new FlowLayout());
        searchField = new JTextField(20);
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchEntries());
        
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        
        // Right side - Lock button
        lockButton = new JButton("Lock Diary");
        lockButton.addActionListener(e -> toggleLock());
        
        panel.add(leftSide, BorderLayout.WEST);
        panel.add(searchPanel, BorderLayout.CENTER);
        panel.add(lockButton, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setPreferredSize(new Dimension(300, 0));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // Entry list
        listModel = new DefaultListModel<>();
        entryList = new JList<>(listModel);
        entryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        entryList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedEntry();
            }
        });
        
        JScrollPane listScrollPane = new JScrollPane(entryList);
        listScrollPane.setPreferredSize(new Dimension(280, 400));
        
        // Buttons
        JPanel buttonPanel = new JPanel(new GridLayout(5, 1, 5, 5));
        JButton newEntryButton = new JButton("New Entry");
        saveButton = new JButton("Save Entry");
        readButton = new JButton("Read Entry");
        updateButton = new JButton("Update Entry");
        deleteButton = new JButton("Delete Entry");
        
        newEntryButton.addActionListener(e -> createNewEntry());
        saveButton.addActionListener(e -> saveCurrentEntry());
        readButton.addActionListener(e -> readSelectedEntry());
        updateButton.addActionListener(e -> updateSelectedEntry());
        deleteButton.addActionListener(e -> deleteCurrentEntry());
        
        buttonPanel.add(newEntryButton);
        buttonPanel.add(saveButton);
        buttonPanel.add(readButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        
        panel.add(new JLabel("Diary Entries:"), BorderLayout.NORTH);
        panel.add(listScrollPane, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // Heading field
        JPanel headingPanel = new JPanel(new BorderLayout());
        headingPanel.add(new JLabel("Heading:"), BorderLayout.WEST);
        headingField = new JTextField();
        headingField.setFont(new Font("Arial", Font.BOLD, 16));
        headingField.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                hasUnsavedChanges = true;
            }
        });
        headingPanel.add(headingField, BorderLayout.CENTER);
        headingPanel.setBorder(new EmptyBorder(0, 0, 10, 0));
        
        // Text area with improved cursor visibility
        entryTextArea = new JTextPane();
        entryTextArea.setFont(new Font("Arial", Font.PLAIN, 14));
        entryTextArea.setCaretColor(Color.WHITE); // Make cursor white
        
        // Add key listener for real-time formatting
        entryTextArea.addKeyListener(new java.awt.event.KeyAdapter() {
            public void keyReleased(java.awt.event.KeyEvent evt) {
                hasUnsavedChanges = true;
            }
            
            public void keyTyped(java.awt.event.KeyEvent evt) {
                // Apply current formatting to newly typed characters
                SwingUtilities.invokeLater(() -> applyCurrentFormatting());
            }
        });
        
        JScrollPane textScrollPane = new JScrollPane(entryTextArea);
        textScrollPane.setPreferredSize(new Dimension(0, 300));
        
        // Formatting panel
        JPanel formatPanel = createFormatPanel();
        
        // Image panel
        imagePanel = new JPanel();
        imagePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        imageScrollPane = new JScrollPane(imagePanel);
        imageScrollPane.setPreferredSize(new Dimension(0, 150));
        imageScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        imageScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        
        // Image buttons
        JPanel imageButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addImageButton = new JButton("Add Image");
        removeImageButton = new JButton("Remove Selected Image");
        addImageButton.addActionListener(e -> addImage());
        removeImageButton.addActionListener(e -> removeImage());
        imageButtonPanel.add(addImageButton);
        imageButtonPanel.add(removeImageButton);
        
        // Layout
        JPanel topSection = new JPanel(new BorderLayout());
        topSection.add(headingPanel, BorderLayout.NORTH);
        topSection.add(formatPanel, BorderLayout.CENTER);
        
        JPanel bottomSection = new JPanel(new BorderLayout());
        bottomSection.add(new JLabel("Images:"), BorderLayout.NORTH);
        bottomSection.add(imageButtonPanel, BorderLayout.CENTER);
        bottomSection.add(imageScrollPane, BorderLayout.SOUTH);
        
        panel.add(topSection, BorderLayout.NORTH);
        panel.add(textScrollPane, BorderLayout.CENTER);
        panel.add(bottomSection, BorderLayout.SOUTH);
        
        return panel;
    }
    
    private JPanel createFormatPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        // Font size slider
        JLabel fontLabel = new JLabel("Font Size:");
        fontSizeSlider = new JSlider(8, 24, 14);
        fontSizeSlider.addChangeListener(e -> updateFontSize());
        
        // Color chooser button - more dynamic
        colorButton = new JButton("Text Color");
        colorButton.addActionListener(e -> chooseTextColor());
        
        // Toggle buttons for Bold and Italic - more interactive
        boldButton = new JToggleButton("B");
        boldButton.setFont(new Font("Arial", Font.BOLD, 14));
        boldButton.setToolTipText("Bold (Toggle on/off)");
        boldButton.addActionListener(e -> {
            isBoldMode = boldButton.isSelected();
            updateButtonStates();
        });
        
        italicButton = new JToggleButton("I");
        italicButton.setFont(new Font("Arial", Font.ITALIC, 14));
        italicButton.setToolTipText("Italic (Toggle on/off)");
        italicButton.addActionListener(e -> {
            isItalicMode = italicButton.isSelected();
            updateButtonStates();
        });
        
        // Clear formatting button
        JButton clearFormatButton = new JButton("Clear Format");
        clearFormatButton.setToolTipText("Reset to normal text");
        clearFormatButton.addActionListener(e -> clearFormatting());
        
        panel.add(fontLabel);
        panel.add(fontSizeSlider);
        panel.add(colorButton);
        panel.add(boldButton);
        panel.add(italicButton);
        panel.add(clearFormatButton);
        
        return panel;
    }
    
    private void applyCurrentFormatting() {
        if (entryTextArea.getDocument().getLength() == 0) return;
        
        int caretPos = entryTextArea.getCaretPosition();
        if (caretPos > 0) {
            StyledDocument doc = entryTextArea.getStyledDocument();
            SimpleAttributeSet attrs = new SimpleAttributeSet();
            
            // Apply current formatting state
            StyleConstants.setBold(attrs, isBoldMode);
            StyleConstants.setItalic(attrs, isItalicMode);
            StyleConstants.setForeground(attrs, currentTextColor);
            StyleConstants.setFontSize(attrs, fontSizeSlider.getValue());
            
            // Apply to the character just typed
            doc.setCharacterAttributes(caretPos - 1, 1, attrs, false);
        }
    }
    
    private void updateButtonStates() {
        // Update button appearance based on current mode
        if (isBoldMode) {
            boldButton.setBackground(new Color(100, 150, 200));
        } else {
            boldButton.setBackground(new Color(70, 130, 180));
        }
        
        if (isItalicMode) {
            italicButton.setBackground(new Color(100, 150, 200));
        } else {
            italicButton.setBackground(new Color(70, 130, 180));
        }
    }
    
    private void clearFormatting() {
        isBoldMode = false;
        isItalicMode = false;
        currentTextColor = Color.WHITE;
        
        boldButton.setSelected(false);
        italicButton.setSelected(false);
        colorButton.setBackground(currentTextColor);
        
        updateButtonStates();
        // Removed popup - formatting clear happens silently
    }
    
    private void applyDarkTheme() {
        Color darkBg = new Color(45, 45, 45);
        Color darkFg = Color.WHITE;
        Color accentColor = new Color(70, 130, 180);
        
        UIManager.put("Panel.background", darkBg);
        UIManager.put("Label.foreground", darkFg);
        UIManager.put("Button.background", accentColor);
        UIManager.put("Button.foreground", darkFg);
        UIManager.put("TextField.background", darkBg);
        UIManager.put("TextField.foreground", darkFg);
        UIManager.put("TextField.caretForeground", darkFg); // White cursor for text fields
        UIManager.put("List.background", darkBg);
        UIManager.put("List.foreground", darkFg);
        UIManager.put("TextPane.background", darkBg);
        UIManager.put("TextPane.foreground", darkFg);
        UIManager.put("TextPane.caretForeground", darkFg); // White cursor for text pane
        UIManager.put("OptionPane.messageForeground", darkFg);
        UIManager.put("OptionPane.background", darkBg);
        
        SwingUtilities.updateComponentTreeUI(this);
    }
    
    private void showLoginDialog() {
        JDialog loginDialog = new JDialog(this, "Diary Login", true);
        loginDialog.setSize(350, 200);
        loginDialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setBackground(new Color(45, 45, 45));
        
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setForeground(Color.WHITE);
        JTextField usernameField = new JTextField();
        usernameField.setBackground(new Color(45, 45, 45));
        usernameField.setForeground(Color.WHITE);
        usernameField.setCaretColor(Color.WHITE);
        
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setForeground(Color.WHITE);
        JPasswordField passwordField = new JPasswordField();
        passwordField.setBackground(new Color(45, 45, 45));
        passwordField.setForeground(Color.WHITE);
        passwordField.setCaretColor(Color.WHITE);
        
        JButton loginButton = new JButton("Login");
        
        loginButton.setBackground(new Color(70, 130, 180));
        loginButton.setForeground(Color.WHITE);
        
        loginButton.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            if (authenticateUser(username, password)) {
                userName = username;
                userPassword = password;
                userLabel.setText("This diary belongs to: " + userName);
                loginDialog.dispose();
                setVisible(true);
            } else {
                showMessageDialog(loginDialog, "Invalid username or password!");
            }
        });
        
        // Add empty panel for spacing
        JPanel emptyPanel = new JPanel();
        emptyPanel.setBackground(new Color(45, 45, 45));
        
        panel.add(usernameLabel);
        panel.add(usernameField);
        panel.add(passwordLabel);
        panel.add(passwordField);
        panel.add(emptyPanel);
        panel.add(loginButton);
        
        loginDialog.add(panel);
        loginDialog.getContentPane().setBackground(new Color(45, 45, 45));
        loginDialog.setVisible(true);
    }
    
    private boolean authenticateUser(String username, String password) {
        try {
            File userFile = new File(USER_FILE);
            if (!userFile.exists()) return false;
            
            // Read encrypted user data
            FileInputStream fis = new FileInputStream(userFile);
            byte[] encryptedData = fis.readAllBytes();
            fis.close();
            
            // Decrypt data
            byte[] decryptedData = decrypt(encryptedData);
            String userData = new String(decryptedData);
            String[] parts = userData.split(":");
            
            if (parts.length == 2) {
                String storedUsername = parts[0];
                String storedPasswordHash = parts[1];
                return storedUsername.equals(username) && storedPasswordHash.equals(hashPassword(password));
            }
            
            return false;
        } catch (Exception e) {
            return false;
        }
    }
    
    private void saveUserData(String username, String password) {
        try {
            String userData = username + ":" + hashPassword(password);
            byte[] encryptedData = encrypt(userData.getBytes());
            
            FileOutputStream fos = new FileOutputStream(USER_FILE);
            fos.write(encryptedData);
            fos.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return password;
        }
    }
    
    private void updateDateLabel() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, MMMM dd, yyyy");
        dateLabel.setText(sdf.format(new Date()));
    }
    
    private void createNewEntry() {
        if (isLocked) {
            showMessageDialog(this, "Diary is locked!");
            return;
        }
        
        if (hasUnsavedChanges) {
            int result = showConfirmDialog(this,
                "You have unsaved changes. Do you want to save before creating a new entry?",
                "Unsaved Changes",
                JOptionPane.YES_NO_CANCEL_OPTION);
            
            if (result == JOptionPane.YES_OPTION) {
                saveCurrentEntry();
            } else if (result == JOptionPane.CANCEL_OPTION) {
                return;
            }
        }
        
        DiaryEntry newEntry = new DiaryEntry();
        newEntry.setDate(new Date());
        newEntry.setHeading("New Entry");
        newEntry.setContent("");
        newEntry.setImages(new ArrayList<>());
        
        entries.add(0, newEntry);
        listModel.insertElementAt(newEntry, 0);
        entryList.setSelectedIndex(0);
        currentEntry = newEntry;
        
        headingField.setText(newEntry.getHeading());
        entryTextArea.setText("");
        updateImagePanel();
        entryTextArea.requestFocus();
        hasUnsavedChanges = false;
        
        // Reset formatting state for new entry
        clearFormatting();
    }
    
    private void loadSelectedEntry() {
        if (isLocked) return;
        
        DiaryEntry selected = entryList.getSelectedValue();
        if (selected != null) {
            currentEntry = selected;
            headingField.setText(selected.getHeading());
            
            // Load formatted content if available
            if (selected.getFormattedContent() != null) {
                // CREATE A NEW DOCUMENT AND COPY CONTENT INSTEAD OF DIRECT ASSIGNMENT
                try {
                    StyledDocument newDoc = new javax.swing.text.DefaultStyledDocument();
                    StyledDocument sourceDoc = selected.getFormattedContent();
                    
                    // Copy all content with formatting
                    String text = sourceDoc.getText(0, sourceDoc.getLength());
                    newDoc.insertString(0, text, null);
                    
                    // Copy character attributes
                    for (int i = 0; i < text.length(); i++) {
                        AttributeSet attrs = sourceDoc.getCharacterElement(i).getAttributes();
                        newDoc.setCharacterAttributes(i, 1, attrs, false);
                    }
                    
                    entryTextArea.setStyledDocument(newDoc);
                } catch (Exception e) {
                    entryTextArea.setText(selected.getContent());
                }
            } else {
                entryTextArea.setText(selected.getContent());
            }
            
            updateImagePanel();
            hasUnsavedChanges = false;
            
            // Reset formatting state when loading entry
            clearFormatting();
        }
    }

    private void showFullSizeImage(BufferedImage image) {
        JDialog imageDialog = new JDialog(this, "Full Size Image", true);
        imageDialog.setSize(600, 600);
        imageDialog.setLocationRelativeTo(this);
        
        JLabel imageLabel = new JLabel(new ImageIcon(image));
        JScrollPane scrollPane = new JScrollPane(imageLabel);
        scrollPane.getViewport().setBackground(new Color(45, 45, 45));
        
        imageDialog.add(scrollPane);
        imageDialog.getContentPane().setBackground(new Color(45, 45, 45));
        imageDialog.setVisible(true);
    }
    
    private void readSelectedEntry() {
        if (isLocked) {
            showMessageDialog(this, "Diary is locked!");
            return;
        }
        
        DiaryEntry selected = entryList.getSelectedValue();
        if (selected == null) {
            showMessageDialog(this, "Please select an entry to read.");
            return;
        }
        
        // Create read-only dialog with proper formatting support
        JDialog readDialog = new JDialog(this, "Read Entry: " + selected.getHeading(), true);
        readDialog.setSize(800, 700);
        readDialog.setLocationRelativeTo(this);
        
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));
        panel.setBackground(new Color(45, 45, 45));
        
        JLabel headingLabel = new JLabel(selected.getHeading());
        headingLabel.setFont(new Font("Arial", Font.BOLD, 18));
        headingLabel.setHorizontalAlignment(SwingConstants.CENTER);
        headingLabel.setForeground(Color.WHITE);
        
        // Use JTextPane to preserve formatting
        JTextPane contentPane = new JTextPane();
        contentPane.setEditable(false);
        contentPane.setBackground(new Color(45, 45, 45));
        contentPane.setCaretColor(Color.WHITE);
        
        // Load the formatted document if available, otherwise use plain text
        if (selected.getFormattedContent() != null) {
            contentPane.setStyledDocument(selected.getFormattedContent());
        } else {
            contentPane.setText(selected.getContent());
            contentPane.setForeground(Color.WHITE);
            contentPane.setFont(new Font("Arial", Font.PLAIN, 14));
        }
        
        JScrollPane contentScroll = new JScrollPane(contentPane);
        contentScroll.getViewport().setBackground(new Color(45, 45, 45));
        
        // Add images panel for read view
        JPanel readImagePanel = new JPanel();
        readImagePanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        readImagePanel.setBackground(new Color(45, 45, 45));
        
        if (selected.getImages() != null && !selected.getImages().isEmpty()) {
            for (byte[] imageData : selected.getImages()) {
                try {
                    ByteArrayInputStream bis = new ByteArrayInputStream(imageData);
                    BufferedImage image = ImageIO.read(bis);
                    
                    // Scale image for display
                    Image scaledImage = image.getScaledInstance(150, 150, Image.SCALE_SMOOTH);
                    ImageIcon icon = new ImageIcon(scaledImage);
                    
                    JLabel imageLabel = new JLabel(icon);
                    imageLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
                    imageLabel.setToolTipText("Double-click to view full size");
                    
                    // Add double-click listener for full-size view
                    imageLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                        public void mouseClicked(java.awt.event.MouseEvent evt) {
                            if (evt.getClickCount() == 2) {
                                showFullSizeImage(image);
                            }
                        }
                    });
                    
                    readImagePanel.add(imageLabel);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        
        JScrollPane imageScrollPane = new JScrollPane(readImagePanel);
        imageScrollPane.setPreferredSize(new Dimension(0, 180));
        imageScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        imageScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        imageScrollPane.getViewport().setBackground(new Color(45, 45, 45));
        
        // Layout the dialog
        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.add(contentScroll, BorderLayout.CENTER);
        
        if (!selected.getImages().isEmpty()) {
            JLabel imagesLabel = new JLabel("Images:");
            imagesLabel.setForeground(Color.WHITE);
            imagesLabel.setBorder(new EmptyBorder(10, 0, 5, 0));
            
            JPanel bottomPanel = new JPanel(new BorderLayout());
            bottomPanel.setBackground(new Color(45, 45, 45));
            bottomPanel.add(imagesLabel, BorderLayout.NORTH);
            bottomPanel.add(imageScrollPane, BorderLayout.CENTER);
            
            contentPanel.add(bottomPanel, BorderLayout.SOUTH);
        }
        
        panel.add(headingLabel, BorderLayout.NORTH);
        panel.add(contentPanel, BorderLayout.CENTER);
        
        readDialog.add(panel);
        readDialog.getContentPane().setBackground(new Color(45, 45, 45));
        readDialog.setVisible(true);
    }
    
    private void updateSelectedEntry() {
        if (isLocked) {
            showMessageDialog(this, "Diary is locked!");
            return;
        }
        
        DiaryEntry selected = entryList.getSelectedValue();
        if (selected == null) {
            showMessageDialog(this, "Please select an entry to update.");
            return;
        }
        
        loadSelectedEntry();
        showMessageDialog(this, "Entry loaded for editing. Make your changes and click Save.");
    }
    
    private void saveCurrentEntry() {
        if (isLocked || currentEntry == null) return;
        
        // Save the formatted content with all styling information
        currentEntry.setHeading(headingField.getText().trim());
        if (currentEntry.getHeading().isEmpty()) {
            currentEntry.setHeading("Untitled Entry");
        }
        
        // CREATE A COPY OF THE DOCUMENT INSTEAD OF DIRECT ASSIGNMENT
        try {
            StyledDocument currentDoc = entryTextArea.getStyledDocument();
            StyledDocument copyDoc = new javax.swing.text.DefaultStyledDocument();
            
            // Copy all content with formatting
            String text = currentDoc.getText(0, currentDoc.getLength());
            copyDoc.insertString(0, text, null);
            
            // Copy character attributes
            for (int i = 0; i < text.length(); i++) {
                AttributeSet attrs = currentDoc.getCharacterElement(i).getAttributes();
                copyDoc.setCharacterAttributes(i, 1, attrs, false);
            }
            
            currentEntry.setFormattedContent(copyDoc);
        } catch (Exception e) {
            // Fallback to plain text
            currentEntry.setContent(entryTextArea.getText());
        }
        
        currentEntry.setLastModified(new Date());
        
        // Update the list display
        int index = entries.indexOf(currentEntry);
        if (index >= 0) {
            listModel.setElementAt(currentEntry, index);
        }
        
        saveData();
        hasUnsavedChanges = false;
    }
    
    private void deleteCurrentEntry() {
        if (isLocked || currentEntry == null) return;
        
        int result = showConfirmDialog(this, 
            "Are you sure you want to delete this entry?", 
            "Confirm Delete", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            entries.remove(currentEntry);
            listModel.removeElement(currentEntry);
            headingField.setText("");
            entryTextArea.setText("");
            updateImagePanel();
            currentEntry = null;
            hasUnsavedChanges = false;
            saveData();
            clearFormatting();
        }
    }
    
    private void searchEntries() {
        String searchTerm = searchField.getText().toLowerCase();
        if (searchTerm.isEmpty()) {
            refreshEntryList();
            return;
        }
        
        listModel.clear();
        for (DiaryEntry entry : entries) {
            if (entry.getHeading().toLowerCase().contains(searchTerm) ||
                entry.getContent().toLowerCase().contains(searchTerm)) {
                listModel.addElement(entry);
            }
        }
    }
    
    private void refreshEntryList() {
        listModel.clear();
        for (DiaryEntry entry : entries) {
            listModel.addElement(entry);
        }
    }
    
    private void toggleLock() {
        if (!isLocked) {
            // Locking the diary
            if (hasUnsavedChanges) {
                int result = showConfirmDialog(this,
                    "You have unsaved changes. They will be lost if you lock the diary. Continue?",
                    "Unsaved Changes Warning",
                    JOptionPane.YES_NO_OPTION);
                
                if (result != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            
            // Go back to login screen
            dispose();
            SwingUtilities.invokeLater(() -> new PrivateDiarySystem());
        }
    }
    
    private void updateFontSize() {
        int fontSize = fontSizeSlider.getValue();
        Font currentFont = entryTextArea.getFont();
        entryTextArea.setFont(new Font(currentFont.getName(), currentFont.getStyle(), fontSize));
    }
    
    private void chooseTextColor() {
        Color color = JColorChooser.showDialog(this, "Choose Text Color", currentTextColor);
        if (color != null) {
            currentTextColor = color;
            colorButton.setBackground(color);
            
            // Show feedback
            String colorName = String.format("RGB(%d,%d,%d)", color.getRed(), color.getGreen(), color.getBlue());
            showMessageDialog(this, "Text color changed to: " + colorName);
        }
    }
    
    private void addImage() {
        if (isLocked || currentEntry == null) {
            showMessageDialog(this, "Please select an entry first!");
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        FileNameExtensionFilter filter = new FileNameExtensionFilter(
            "Image files", "jpg", "jpeg", "png", "gif", "bmp");
        fileChooser.setFileFilter(filter);
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                File selectedFile = fileChooser.getSelectedFile();
                BufferedImage image = ImageIO.read(selectedFile);
                
                // Convert to byte array for storage
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                String format = getFileExtension(selectedFile.getName());
                ImageIO.write(image, format, baos);
                byte[] imageData = baos.toByteArray();
                
                currentEntry.addImage(imageData);
                updateImagePanel();
                hasUnsavedChanges = true;
                
            } catch (IOException e) {
                showMessageDialog(this, "Error loading image: " + e.getMessage());
            }
        }
    }
    
    private void removeImage() {
        if (isLocked || currentEntry == null) {
            showMessageDialog(this, "Please select an entry first!");
            return;
        }
        
        Component[] components = imagePanel.getComponents();
        for (Component comp : components) {
            if (comp instanceof JLabel && ((JLabel) comp).getBorder() != null) {
                // Found selected image
                int index = java.util.Arrays.asList(components).indexOf(comp);
                if (index >= 0 && index < currentEntry.getImages().size()) {
                    currentEntry.getImages().remove(index);
                    updateImagePanel();
                    hasUnsavedChanges = true;
                    showMessageDialog(this, "Image removed!");
                    return;
                }
            }
        }
        showMessageDialog(this, "Please select an image to remove by clicking on it first.");
    }
    
    private String getFileExtension(String fileName) {
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            return fileName.substring(lastDotIndex + 1).toLowerCase();
        }
        return "jpg"; // default
    }
    
    private void updateImagePanel() {
        imagePanel.removeAll();
        if (currentEntry != null && currentEntry.getImages() != null) {
            for (int i = 0; i < currentEntry.getImages().size(); i++) {
                try {
                    byte[] imageData = currentEntry.getImages().get(i);
                    ByteArrayInputStream bis = new ByteArrayInputStream(imageData);
                    BufferedImage image = ImageIO.read(bis);
                    
                    // Scale image for display
                    Image scaledImage = image.getScaledInstance(100, 100, Image.SCALE_SMOOTH);
                    ImageIcon icon = new ImageIcon(scaledImage);
                    
                    JLabel imageLabel = new JLabel(icon);
                    imageLabel.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
                    imageLabel.setToolTipText("Click to select for removal");
                    
                    // Add click listener for selection
                    final int index = i;
                    imageLabel.addMouseListener(new java.awt.event.MouseAdapter() {
                        public void mouseClicked(java.awt.event.MouseEvent evt) {
                            // Clear previous selections
                            for (Component comp : imagePanel.getComponents()) {
                                if (comp instanceof JLabel) {
                                    ((JLabel) comp).setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
                                }
                            }
                            // Highlight selected image
                            imageLabel.setBorder(BorderFactory.createLineBorder(Color.YELLOW, 3));
                        }
                    });
                    
                    imagePanel.add(imageLabel);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        imagePanel.revalidate();
        imagePanel.repaint();
    }
    
    private byte[] encrypt(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        
        // Generate random IV
        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);
        byte[] encryptedData = cipher.doFinal(data);
        
        // Combine IV and encrypted data
        byte[] result = new byte[iv.length + encryptedData.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(encryptedData, 0, result, iv.length, encryptedData.length);
        
        return result;
    }
    
    private byte[] decrypt(byte[] encryptedData) throws Exception {
        // Extract IV
        byte[] iv = new byte[16];
        System.arraycopy(encryptedData, 0, iv, 0, iv.length);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);
        
        // Extract encrypted content
        byte[] encrypted = new byte[encryptedData.length - 16];
        System.arraycopy(encryptedData, 16, encrypted, 0, encrypted.length);
        
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);
        
        return cipher.doFinal(encrypted);
    }
    
    private void saveData() {
        try {
            // Create data string
            StringBuilder sb = new StringBuilder();
            for (DiaryEntry entry : entries) {
                sb.append(entry.serialize()).append("\n---ENTRY_SEPARATOR---\n");
            }
            
            // Encrypt and save
            byte[] encryptedData = encrypt(sb.toString().getBytes());
            FileOutputStream fos = new FileOutputStream(DATA_FILE);
            fos.write(encryptedData);
            fos.close();
            
        } catch (Exception e) {
            showMessageDialog(this, "Error saving data: " + e.getMessage());
        }
    }
    
    private void loadData() {
        try {
            File dataFile = new File(DATA_FILE);
            if (!dataFile.exists()) return;
            
            // Read and decrypt data
            FileInputStream fis = new FileInputStream(dataFile);
            byte[] encryptedData = fis.readAllBytes();
            fis.close();
            
            byte[] decryptedData = decrypt(encryptedData);
            String data = new String(decryptedData);
            
            // Parse entries
            String[] entryStrings = data.split("\n---ENTRY_SEPARATOR---\n");
            for (String entryString : entryStrings) {
                if (!entryString.trim().isEmpty()) {
                    DiaryEntry entry = DiaryEntry.deserialize(entryString);
                    if (entry != null) {
                        entries.add(entry);
                        listModel.addElement(entry);
                    }
                }
            }
            
        } catch (Exception e) {
            // If decryption fails, start fresh
            entries.clear();
            listModel.clear();
        }
    }
    
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getLookAndFeel());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> new PrivateDiarySystem());
    }
}

// DiaryEntry class
class DiaryEntry {
    private Date date;
    private Date lastModified;
    private String heading;
    private String content;
    private List<byte[]> images;
    private StyledDocument formattedContent; // For rich text support
    
    public DiaryEntry() {
        this.date = new Date();
        this.lastModified = new Date();
        this.heading = "";
        this.content = "";
        this.images = new ArrayList<>();
    }

    public StyledDocument getFormattedContent() { return formattedContent; }
    public void setFormattedContent(StyledDocument formattedContent) { 
        this.formattedContent = formattedContent; 
    }
    
    // Getters and setters
    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }
    
    public Date getLastModified() { return lastModified; }
    public void setLastModified(Date lastModified) { this.lastModified = lastModified; }
    
    public String getHeading() { return heading; }
    public void setHeading(String heading) { this.heading = heading; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public List<byte[]> getImages() { return images; }
    public void setImages(List<byte[]> images) { this.images = images; }
    public void addImage(byte[] image) { this.images.add(image); }
    
    @Override
    public String toString() {
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy");
        return heading + " (" + sdf.format(date) + ")";
    }
    
    public String serialize() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("DATE:").append(date.getTime()).append("\n");
            sb.append("LAST_MODIFIED:").append(lastModified.getTime()).append("\n");
            sb.append("HEADING:").append(Base64.getEncoder().encodeToString(heading.getBytes())).append("\n");
            sb.append("CONTENT:").append(Base64.getEncoder().encodeToString(content.getBytes())).append("\n");
            
            // Serialize formatted content if available
            if (formattedContent != null) {
                try {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    ObjectOutputStream oos = new ObjectOutputStream(baos);
                    oos.writeObject(formattedContent);
                    oos.close();
                    sb.append("FORMATTED_CONTENT:").append(Base64.getEncoder().encodeToString(baos.toByteArray())).append("\n");
                } catch (Exception e) {
                    // If serialization fails, just save plain text
                    sb.append("FORMATTED_CONTENT:").append("\n");
                }
            } else {
                sb.append("FORMATTED_CONTENT:").append("\n");
            }
            
            sb.append("IMAGE_COUNT:").append(images.size()).append("\n");
            
            for (int i = 0; i < images.size(); i++) {
                sb.append("IMAGE_").append(i).append(":").append(Base64.getEncoder().encodeToString(images.get(i))).append("\n");
            }
            
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
    
    public static DiaryEntry deserialize(String data) {
        try {
            DiaryEntry entry = new DiaryEntry();
            String[] lines = data.split("\n");
            
            for (String line : lines) {
                if (line.startsWith("DATE:")) {
                    entry.date = new Date(Long.parseLong(line.substring(5)));
                } else if (line.startsWith("LAST_MODIFIED:")) {
                    entry.lastModified = new Date(Long.parseLong(line.substring(14)));
                } else if (line.startsWith("HEADING:")) {
                    entry.heading = new String(Base64.getDecoder().decode(line.substring(8)));
                } else if (line.startsWith("CONTENT:")) {
                    entry.content = new String(Base64.getDecoder().decode(line.substring(8)));
                } else if (line.startsWith("FORMATTED_CONTENT:")) {
                    String formattedData = line.substring(18);
                    if (!formattedData.isEmpty()) {
                        try {
                            byte[] formattedBytes = Base64.getDecoder().decode(formattedData);
                            ByteArrayInputStream bais = new ByteArrayInputStream(formattedBytes);
                            ObjectInputStream ois = new ObjectInputStream(bais);
                            entry.formattedContent = (StyledDocument) ois.readObject();
                            ois.close();
                        } catch (Exception e) {
                            // If deserialization fails, formatted content remains null
                            entry.formattedContent = null;
                        }
                    }
                } else if (line.startsWith("IMAGE_COUNT:")) {
                    int imageCount = Integer.parseInt(line.substring(12));
                    entry.images = new ArrayList<>(imageCount);
                } else if (line.startsWith("IMAGE_")) {
                    int colonIndex = line.indexOf(":");
                    if (colonIndex > 0) {
                        byte[] imageData = Base64.getDecoder().decode(line.substring(colonIndex + 1));
                        entry.images.add(imageData);
                    }
                }
            }
            
            return entry;
        } catch (Exception e) {
            return null;
        }
    }
}