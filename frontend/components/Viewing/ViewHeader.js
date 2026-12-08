import { faDatabase, faPencilAlt, faTrash } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import styles from '../../styles/view.module.css';

import React, { useRef, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { useState } from 'react';
import { useRouter } from 'next/router';

import axios from 'axios';

import Link from 'next/link';

import getConfig from 'next/config';
import { processUrl } from '../Admin/Registries';
import getMemberOfCollections from '../../sparql/getMemberOfCollections';
import getQueryResponse from '../../sparql/tools/getQueryResponse';
import showdown from 'showdown';
const { publicRuntimeConfig } = getConfig();
const sdconverter = new showdown.Converter();

function renderSplitTitle(title) {
  const maxLen = 30; // maximum length before splitting
  if (!title || title.length <= maxLen) return title;

  // Prefer to break at an underscore before maxLen, otherwise hard break
  const underscoreIndex = title.lastIndexOf('_', maxLen);
  const breakIndex = underscoreIndex > -1 ? underscoreIndex : maxLen;

  const firstPart = title.slice(0, breakIndex);
  const secondPart =
    underscoreIndex > -1 ? title.slice(breakIndex + 1) : title.slice(breakIndex);

  return (
    <>
      {firstPart}
      <br />
      {secondPart}
    </>
  );
}

export default function ViewHeader(properties) {
  const [displayedTitle, setDisplayedTitle] = useState(properties.name);  // New state for the displayed title
  const [isEditingTitle, setIsEditingTitle] = useState(false);
  const [editedTitle, setEditedTitle] = useState(properties.name);

  const [displayedDescription, setDisplayedDescription] = useState(properties.description);
  const [isEditingDescription, setIsEditingDescription] = useState(false);
  const [editedDescription, setEditedDescription] = useState(properties.description);
  const [counts, setCounts] = useState({ twins: 0, uses: 0, similar: 0 });
  const [parentCollectionUrl, setParentCollectionUrl] = useState(null);

  const token = useSelector(state => state.user.token);
  const dispatch = useDispatch();
  const registries = JSON.parse(localStorage.getItem('registries')) || {};

  useEffect(() => {
    const base = `${publicRuntimeConfig.backend}/${getAfterThirdSlash(properties.uri)}`;
    const headers = {};
    if (token) {
      headers["X-authorization"] = token;
    }

    Promise.all([
      axios.get(`${base}/twinsCount`, { headers }),
      axios.get(`${base}/usesCount`, { headers }),
      axios.get(`${base}/similarCount`, { headers })
    ])
    .then(([twinsRes, usesRes, similarRes]) => {
      setCounts({
        twins: twinsRes.data.count ?? twinsRes.data,
        uses: usesRes.data.count ?? usesRes.data,
        similar: similarRes.data.count ?? similarRes.data
      });
    })
    .catch(err => console.error("Error fetching linked counts:", err));
  }, [properties.uri, token]);

  // Resolve parent collection for "Back to Collection"; hide when none (e.g. root collection)
  useEffect(() => {
    let cancelled = false;
    setParentCollectionUrl(null);

    if (!properties.uri) return undefined;

    getQueryResponse(
      dispatch,
      getMemberOfCollections,
      { uri: properties.uri },
      token
    )
      .then(async collections => {
        if (cancelled) return;
        if (!collections || collections.length === 0) {
          setParentCollectionUrl(null);
          return;
        }
        const processed = await processUrl(collections[0].subject, registries);
        if (cancelled) return;
        setParentCollectionUrl(
          processed.urlRemovedForLink || processed.original || null
        );
      })
      .catch(err => {
        if (!cancelled) {
          console.error('Error fetching parent collection:', err);
          setParentCollectionUrl(null);
        }
      });

    return () => {
      cancelled = true;
    };
  }, [properties.uri, token, dispatch]);

  const theme = JSON.parse(localStorage.getItem('theme')) || {};

  var displayTitle = properties.type;
  if (properties.type.includes('#')) {
    displayTitle = properties.type.split('#')[1];
  }
  if (properties.type.includes('http://') || properties.type.includes('https://')) {
    const parts = properties.type.split('/');
    displayTitle = parts[parts.length - 1];
  }  
  var displayLink = properties.type;

  const descriptionRef = useRef(null);

  const handleEditClick = () => {
    setIsEditingTitle(true);
  };

  const makeEditable = () => {
    setIsEditingDescription(true);
  };

  const objectUriParts = getAfterThirdSlash(properties.uri);

  const isAdmin = useSelector(state => state.user.isAdmin);
  const objectUri = `${publicRuntimeConfig.backend}/${objectUriParts}`;
  const isPublic = properties.uri ? properties.uri.includes('/public/') : false;
  const isOwner = isPublic ? Boolean(isAdmin) : Boolean(properties.isOwner);


  const router = useRouter();
  const twins = () => {
    router.push({
      pathname: `${window.location.pathname}/twins`,
      query: { count: counts.twins }
    });
  };

  const uses = () => {
    router.push({
      pathname: `${window.location.pathname}/uses`,
      query: { count: counts.uses }
    });
  };

  const similar = () => {
    router.push({
      pathname: `${window.location.pathname}/similar`,
      query: { count: counts.similar }
    });
  };

  const saveDescription = () => {
    axios.post(`${objectUri}/edit/description`, {
      previous: properties.description,
      object: editedDescription
    }, {
      headers: {
        "Accept": "text/plain; charset=UTF-8",
        "X-authorization": token
      }
    })
      .then(response => {
        setDisplayedDescription(editedDescription);  // Update the displayed description
        setIsEditingDescription(false); // Exit edit mode
      })
      .catch(error => {
        console.error('Error updating description:', error);
      });
  };

  const confirmDescriptionDeletion = () => {
    // Show a confirmation dialog
    const userConfirmed = window.confirm("Do you want to delete this description?");

    if (userConfirmed) {
      // User clicked "OK"
      deleteDescription();
    } else {
      // User clicked "Cancel", do nothing
    }
  };

  const confirmTitleDeletion = () => {
    // Show a confirmation dialog
    const userConfirmed = window.confirm("Do you want to delete this description?");

    if (userConfirmed) {
      // User clicked "OK"
      deleteTitle();
    } else {
      // User clicked "Cancel", do nothing
    }
  };

  const deleteDescription = () => {
    axios.post(`${objectUri}/remove/description`, {
      object: properties.description
    }, {
      headers: {
        "Accept": "text/plain; charset=UTF-8",
        "X-authorization": token
      }
    })
      .then(response => {
        // Successfully deleted the description, now reset the relevant states
        setDisplayedDescription('');  // Reset the displayed description
        setEditedDescription('');
        setIsEditingDescription(false); // Exit edit mode if it's active
      })
      .catch(error => {
        console.error('Error removing description:', error);
      });
  };

  const deleteTitle = () => {
    axios.post(`${objectUri}/remove/title`, {
      object: properties.name
    }, {
      headers: {
        "Accept": "text/plain; charset=UTF-8",
        "X-authorization": token
      }
    })
      .then(response => {
        // Successfully deleted the description, now reset the relevant states
        setDisplayedTitle('');  // Reset the displayed description
        setEditedTitle('');
        setIsEditingTitle(false); // Exit edit mode if it's active
      })
      .catch(error => {
        console.error('Error removing description:', error);
      });
  };


  const handleSaveTitle = () => {
    // Axios POST request to save edited title
    axios.post(`${objectUri}/edit/title`, {
      previous: properties.name,  // original title
      object: editedTitle         // new (edited) title
    }, {
      headers: {
        "Accept": "text/plain; charset=UTF-8",
        "X-authorization": token
      }
    })
      .then(response => {
        setIsEditingTitle(false);
        setDisplayedTitle(editedTitle);  // Update the displayed title
      })
      .catch(error => {
        console.error('Error saving title:', error);
      });
  };

  const handleCancelTitle = () => {
    setEditedTitle(properties.name); // Reset to original title
    setIsEditingTitle(false);
  };

  const checkSBOLExplorer = () => {
    axios.get(`${publicRuntimeConfig.backend}/admin/explorer`, {
      headers: {
        "Accept": "text/plain; charset=UTF-8",
        "X-authorization": token
      }
    })
      .then(response => {
        console.log(response.data);
      })
      .catch(error => {
        console.error('Error checking SBOLExplorer:', error);
      });
  };

  return (
    <div>
      <div className={styles.contentheader}>
        {isEditingTitle ? (
          <div>
            <input
              type="text"
              value={editedTitle}
              onChange={(e) => setEditedTitle(e.target.value)}
            />
            <button className={styles.button} onClick={handleSaveTitle}
              style={{
                backgroundColor: theme?.themeParameters?.[0]?.value || '#333', // Use theme color or default to #333
                color: theme?.themeParameters?.[1]?.value || '#fff', // Use text color from theme or default to #fff
              }}
            >Save</button>
            <button className={styles.button} onClick={handleCancelTitle}
              style={{
                backgroundColor: theme?.themeParameters?.[0]?.value || '#333', // Use theme color or default to #333
                color: theme?.themeParameters?.[1]?.value || '#fff', // Use text color from theme or default to #fff
              }}
            >Cancel</button>
          </div>
        ) : (
          <div className={styles.titleContainer}>
            <h1 className={styles.maintitle}>{renderSplitTitle(displayedTitle)}</h1>
            {isOwner && (
              <>
                <FontAwesomeIcon
                  icon={faPencilAlt}
                  onClick={handleEditClick}
                  className={styles.editIcon}
                  title="Edit title"
                />
                {properties.name.length > 0 && (
                  <FontAwesomeIcon
                    icon={faTrash}
                    size="1x"
                    className={styles.editIcon}
                    title="Remove title"
                    onClick={(e) => {
                      e.stopPropagation();
                      confirmTitleDeletion();
                    }}
                  />
                )}
              </>
            )}
          </div>
        )}
        <Link href={`/search/displayId='${properties.displayId}'&`}>
          <a title="Find all records with the same identifier" target="_blank">
            <h1 className={styles.maintitleid}>({properties.displayId})</h1>
          </a>
        </Link>
      </div>
      <div className={styles.contentinfo}>
        <Link href={displayLink}>
          <a title="Learn more about this RDF type" target="_blank">
            <FontAwesomeIcon
              icon={faDatabase}
              size="1x"
              className={styles.contentinfoicon}
            />
            {displayTitle}
          </a>
        </Link>
      </div>
      <div
        title={displayedDescription.length > 0 ? "Find all records with terms in common with this description" : ""}>
        {isEditingDescription ? (
          <div>
            <input className={styles.description}
              type="text"
              value={editedDescription}
              onChange={(e) => setEditedDescription(e.target.value)}
            />
            <button className={styles.button} onClick={saveDescription}
              style={{
                backgroundColor: theme?.themeParameters?.[0]?.value || '#333', // Use theme color or default to #333
                color: theme?.themeParameters?.[1]?.value || '#fff', // Use text color from theme or default to #fff
              }}
            >Save</button>
            <button className={styles.button} onClick={() => setIsEditingDescription(false)}
              style={{
                backgroundColor: theme?.themeParameters?.[0]?.value || '#333', // Use theme color or default to #333
                color: theme?.themeParameters?.[1]?.value || '#fff', // Use text color from theme or default to #fff
              }}
            >Cancel</button>
          </div>
        ) : (
          <div style={{ display: 'flex', alignItems: 'center' }}>
            <span
              className={styles.descriptiontext}
              style={{ marginRight: '10px' }}
              dangerouslySetInnerHTML={{ __html: sdconverter.makeHtml(displayedDescription || '') }}
            />
            {isOwner && (
              <>
                <FontAwesomeIcon
                  icon={faPencilAlt}
                  size="1x"
                  className={styles.pencilicon}
                  title="Add/Edit description"
                  onClick={(e) => {
                    e.stopPropagation();
                    makeEditable(properties.description);
                  }}
                />
                {properties.description.length > 0 && (
                  <FontAwesomeIcon
                    icon={faTrash}
                    size="1x"
                    className={styles.deleteIcon}
                    title="Remove description"
                    onClick={(e) => {
                      e.stopPropagation();
                      confirmDescriptionDeletion();
                    }}
                  />
                )}
              </>
            )}
          </div>
        )}
      </div>
      <div>
        {/* Safely handle cases where properties.search may be undefined */}
        {(() => {
          const search = properties.search || {};
          return (
            <>
              {/* {search.similar && typeof checkSBOLExplorer?.data === 'string' && ( //TODO: Add check for SBOLExplorer
                <button className={styles.button} onClick={similar}> Similar
                </button>
              )} */}

              {parentCollectionUrl && (
                <button
                  type="button"
                  className={styles.button}
                  onClick={() => router.push(parentCollectionUrl)}
                  style={{
                    backgroundColor: theme?.themeParameters?.[0]?.value || '#333',
                    color: theme?.themeParameters?.[1]?.value || '#fff'
                  }}
                >
                  Back to Root Collection
                </button>
              )}
              {(search.twins || search.uses || search.similar) && (
                <span>Search For:</span>
              )}
              {search.twins && (
                <button
                  className={styles.button}
                  onClick={twins}
                  style={{
                    backgroundColor: theme?.themeParameters?.[0]?.value || '#333',
                    color: theme?.themeParameters?.[1]?.value || '#fff'
                  }}
                >
                  Twins
                </button>
              )}
              {search.uses && (
                <button
                  className={styles.button}
                  onClick={uses}
                  style={{
                    backgroundColor: theme?.themeParameters?.[0]?.value || '#333',
                    color: theme?.themeParameters?.[1]?.value || '#fff'
                  }}
                >
                  Uses
                </button>
              )}
              {search.similar && (
                <button
                  className={styles.button}
                  onClick={similar}
                  style={{
                    backgroundColor: theme?.themeParameters?.[0]?.value || '#333',
                    color: theme?.themeParameters?.[1]?.value || '#fff'
                  }}
                >
                  Similar
                </button>
              )}
            </>
          );
        })()}
      </div>
    </div>
  );
}

export function getAfterThirdSlash(uri) {
  const parts = uri.split('/');
  const afterThirdSlashParts = parts.slice(3);
  return afterThirdSlashParts.join('/');
}
