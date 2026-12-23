(ns cryogen-core.rss
  (:require
   [clojure.string :as str]
   [cryogen-core.io :as cryogen-io]
   [cryogen-core.util :refer [enlive->html-text]]
   [text-decoration.core :refer [cyan]])
  (:import
   [com.rometools.rome.feed.synd
    SyndContentImpl
    SyndEntryImpl
    SyndFeed
    SyndFeedImpl]
   [com.rometools.rome.io SyndFeedOutput]
   [java.io StringWriter]))

(set! *warn-on-reflection* true)

(defn make-entries
  [{:keys [site-url] :as config} posts]
  (for [{:keys [uri title content-dom date] :as post} posts
        :let [entry (SyndEntryImpl/new)
              link (str (if (str/ends-with? site-url "/")
                          (subs site-url 0 (dec (count site-url)))
                          site-url)
                        uri)
              description (SyndContentImpl/new)]]
    (doto entry
      (.setTitle title)
      (.setLink link)
      (.setPublishedDate date)
      (.setDescription (doto description
                         (.setType "text/html")
                         (.setValue (enlive->html-text content-dom)))))))

(defn make-feed [config posts]
  (let [feed (doto (SyndFeedImpl/new)
                   (SyndFeed/.setFeedType "atom_1.0")
                   (SyndFeed/.setTitle (:site-title config))
                   (SyndFeed/.setLink (:site-url config))
                   (SyndFeed/.setDescription (:description config))
                   (SyndFeed/.setEntries (make-entries config posts)))
        w (StringWriter/new)
        output (SyndFeedOutput/new)]
    (SyndFeedOutput/.output output feed w)
    (str w)))

(defn make-filtered-channels [{:keys [rss-filters blog-prefix] :as config} posts-by-tag]
  (doseq [f rss-filters]
    (let [uri (cryogen-io/path "/" blog-prefix (str (name f) ".xml"))]
      (println "\t-->" (cyan uri))
      (cryogen-io/create-file uri (make-feed config (get posts-by-tag f))))))
